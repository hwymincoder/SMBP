package com.hwymin.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Khung rỗng: chưa có entity/repository nào nên chưa cần @EntityScan/@EnableJpaRepositories.
// Thêm annotation đó (theo đúng mẫu PostServiceApplication) khi entity đầu tiên được viết.
@SpringBootApplication
public class UserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(UserServiceApplication.class, args);
	}
}
