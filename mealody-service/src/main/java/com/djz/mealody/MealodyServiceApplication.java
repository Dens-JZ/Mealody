package com.djz.mealody;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;



@SpringBootApplication

  // 测试永远走 dev 配置，不受打包 profile 影
public class MealodyServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(MealodyServiceApplication.class, args);
	}

}
