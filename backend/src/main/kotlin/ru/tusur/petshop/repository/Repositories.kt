package ru.tusur.petshop.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import ru.tusur.petshop.domain.*

interface UserRepository : JpaRepository<AppUser, Long> { fun findByEmailIgnoreCase(email: String): AppUser?; fun existsByEmailIgnoreCase(email: String): Boolean }
interface CategoryRepository : JpaRepository<Category, Long>
interface BrandRepository : JpaRepository<Brand, Long>
interface ProductRepository : JpaRepository<Product, Long>, JpaSpecificationExecutor<Product>
interface OrderRepository : JpaRepository<CustomerOrder, Long> { fun findAllByCustomerIdOrderByCreatedAtDesc(id: Long): List<CustomerOrder> }
interface ReviewRepository : JpaRepository<Review, Long> { fun findAllByProductIdAndApprovedTrueOrderByCreatedAtDesc(id: Long): List<Review> }
