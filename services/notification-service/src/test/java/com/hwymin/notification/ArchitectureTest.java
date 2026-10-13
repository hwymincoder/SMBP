package com.hwymin.notification;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Khoá hướng phụ thuộc giữa các tầng của service: {@code domain/} và {@code application/} KHÔNG được dùng
 * {@code api/} hay {@code infrastructure/} của CHÍNH service này. Chiều ngược lại (api, infrastructure dùng application,
 * domain) là tự do. Luật này chỉ nhìn package của service; import Spring, JPA hay thư viện dùng chung thì không bị chặn.
 * <p>
 * Sao chép sang service mới: đổi DUY NHẤT hằng số {@link #BASE} (và package của file cho khớp thư mục). Nếu gõ sai BASE thì
 * không có class nào được nạp và ArchUnit báo lỗi "failed to check any classes" chứ không im lặng pass.
 * <p>
 * ĐÁNH ĐỔI CÓ CHỦ ĐÍCH, đọc trước khi muốn siết luật này thành clean architecture thuần: {@code domain/} CỐ Ý được mang
 * annotation JPA ({@code jakarta.persistence}) và dùng Spring Data ({@code JpaRepository}); ở đây không có luật nào cấm
 * điều đó. Bản thuần cần một POJO domain tách khỏi entity JPA cùng hai chiều mapper giữa chúng: nhân đôi code tầng dữ liệu
 * và thêm hẳn một tầng dễ sinh bug (quên map field, mất dirty checking, lazy loading) cho một dự án 10 tuần, trong khi
 * lợi ích duy nhất (đổi ORM mà không đụng domain) gần như không bao giờ xảy ra. Thứ ta cần giữ là chiều phụ thuộc: tầng
 * nghiệp vụ không biết HTTP, Kafka, Zeebe hay SQL thô, và những chỗ có lý do thật để đảo phụ thuộc thì mới có port
 * (xem docs/ARCHITECTURE.md).
 */
class ArchitectureTest {

	/** Package gốc của service; mọi luật bên dưới suy ra từ hằng số này. */
	private static final String BASE = "com.hwymin.notification";

	private static final JavaClasses CLASSES = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS).importPackages(BASE);

	@Test
	void domainDoesNotDependOnApiOrInfrastructure() {
		noClasses().that().resideInAPackage(BASE + ".domain..")
				.should().dependOnClassesThat().resideInAnyPackage(BASE + ".api..", BASE + ".infrastructure..")
				.because("domain là lõi nghiệp vụ: nó không được biết cách nó được gọi tới (api) hay lưu/gửi đi (infrastructure)")
				// notification-service chưa có domain/ (chỉ nhận event, gửi email): không có class nào để kiểm thì vẫn pass.
				// Bỏ dòng này khi thêm class đầu tiên vào domain/.
				.allowEmptyShould(true)
				.check(CLASSES);
	}

	@Test
	void applicationDoesNotDependOnApiOrInfrastructure() {
		noClasses().that().resideInAPackage(BASE + ".application..")
				.should().dependOnClassesThat().resideInAnyPackage(BASE + ".api..", BASE + ".infrastructure..")
				.because("use case chỉ điều phối domain: nó không được biết HTTP (api) hay Kafka/Zeebe/SQL thô (infrastructure)")
				.check(CLASSES);
	}
}
