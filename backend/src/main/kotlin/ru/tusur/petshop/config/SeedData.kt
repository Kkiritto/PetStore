package ru.tusur.petshop.config

import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.password.PasswordEncoder
import ru.tusur.petshop.domain.*
import ru.tusur.petshop.repository.*
import java.math.BigDecimal

@Configuration
class SeedData {
 @Bean fun seed(users: UserRepository, cats: CategoryRepository, brands: BrandRepository, products: ProductRepository, encoder: PasswordEncoder) = CommandLineRunner {
  if (!users.existsByEmailIgnoreCase("admin@petshop.local")) users.save(AppUser(fullName="Администратор", email="admin@petshop.local", passwordHash=encoder.encode("admin12345"), role=UserRole.ADMIN))
  if (cats.count() == 0L) {
   val food=cats.save(Category(name="Корм",description="Повседневное питание и лакомства")); val toys=cats.save(Category(name="Игрушки",description="Для игр и активности")); val care=cats.save(Category(name="Уход",description="Уход и гигиена"))
   val brand=brands.save(Brand(name="Хвостатый выбор",country="Россия",description="Качественные товары для питомцев")); val nord=brands.save(Brand(name="NordPet",country="Россия"))
   products.saveAll(listOf(
    Product(name="Корм для кошек «Лосось», 1.5 кг",description="Полнорационный корм с лососем для взрослых кошек.",price=BigDecimal("1290.00"),stock=24,imageUrl="https://images.unsplash.com/photo-1589924691995-400dc9 ecc4?auto=format&fit=crop&w=900&q=80".replace(" ",""),category=food,brand=brand),
    Product(name="Игрушка-мышка с кошачьей мятой",description="Мягкая игрушка для активной игры.",price=BigDecimal("390.00"),stock=38,imageUrl="https://images.unsplash.com/photo-1545249390-6b52e4e0b0d8?auto=format&fit=crop&w=900&q=80",category=toys,brand=nord),
    Product(name="Шампунь для собак, 250 мл",description="Мягкий шампунь для чувствительной кожи.",price=BigDecimal("650.00"),stock=12,imageUrl="https://images.unsplash.com/photo-1583337130417-3346a1be7dee?auto=format&fit=crop&w=900&q=80",category=care,brand=brand),
    Product(name="Сухой корм для собак, 3 кг",description="Сбалансированный рацион для активных собак.",price=BigDecimal("2190.00"),stock=0,imageUrl="https://images.unsplash.com/photo-1589924691995-400dc9ecc4?auto=format&fit=crop&w=900&q=80",category=food,brand=nord),
    Product(name="Мяч для собак с канатом",description="Прочная игрушка для прогулок и тренировок.",price=BigDecimal("790.00"),stock=17,imageUrl="https://images.unsplash.com/photo-1535294435445-d7249524ef2e?auto=format&fit=crop&w=900&q=80",category=toys,brand=brand)
   ))
  }
 }
}
