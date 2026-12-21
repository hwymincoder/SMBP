package com.hwymin.post;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {

		private static final String BASE = "com.hwymin.post";

		private static final JavaClasses CLASSES = new ClassFileImporter()
				.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS).importPackages(BASE);

		@Test
		void domainDoesNotDependOnApiOrInfrastructure() {
			noClasses().that().resideInAPackage(BASE + ".domain..")
					.should().dependOnClassesThat().resideInAnyPackage(BASE + ".api..", BASE + ".infrastructure..")
					.because("domain là lõi nghiệp vụ: nó không được biết cách nó được gọi tới (api) hay lưu/gửi đi (infrastructure)")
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
