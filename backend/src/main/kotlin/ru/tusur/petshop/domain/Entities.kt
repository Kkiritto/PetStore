package ru.tusur.petshop.domain

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant

@Entity @Table(name = "app_users")
class AppUser(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
    @Column(nullable = false) var fullName: String = "",
    @Column(nullable = false, unique = true) var email: String = "",
    var phone: String? = null,
    @Column(nullable = false) var passwordHash: String = "",
    @Enumerated(EnumType.STRING) @Column(nullable = false) var role: UserRole = UserRole.CLIENT
)
enum class UserRole { ADMIN, CLIENT }

@Entity @Table(name = "categories")
class Category(@Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
               @Column(nullable = false, unique = true) var name: String = "",
               @Column(length = 1000) var description: String? = null)
@Entity @Table(name = "brands")
class Brand(@Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
           @Column(nullable = false, unique = true) var name: String = "",
           var country: String? = null,
           @Column(length = 1000) var description: String? = null)
@Entity @Table(name = "products")
class Product(@Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
             @Column(nullable = false) var name: String = "",
             @Column(length = 3000) var description: String? = null,
             @Column(nullable = false, precision = 12, scale = 2) var price: BigDecimal = BigDecimal.ZERO,
             @Column(nullable = false) var stock: Int = 0,
             var imageUrl: String? = null,
             @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(nullable = false) var category: Category = Category(),
             @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(nullable = false) var brand: Brand = Brand())
@Entity @Table(name = "customer_orders")
class CustomerOrder(@Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
                    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(nullable = false) var customer: AppUser = AppUser(),
                    @Column(nullable = false) var createdAt: Instant = Instant.now(),
                    @Enumerated(EnumType.STRING) @Column(nullable = false) var status: OrderStatus = OrderStatus.NEW,
                    @Column(nullable = false, precision = 12, scale = 2) var total: BigDecimal = BigDecimal.ZERO,
                    @OneToMany(mappedBy = "order", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER) var items: MutableList<OrderItem> = mutableListOf())
enum class OrderStatus { NEW, PAID, PROCESSING, SHIPPED, COMPLETED, CANCELLED }
@Entity @Table(name = "order_items")
class OrderItem(@Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
                @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(nullable = false) var order: CustomerOrder? = null,
                @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(nullable = false) var product: Product = Product(),
                @Column(nullable = false) var quantity: Int = 1,
                @Column(nullable = false, precision = 12, scale = 2) var unitPrice: BigDecimal = BigDecimal.ZERO)
@Entity @Table(name = "reviews")
class Review(@Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Long? = null,
             @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(nullable = false) var customer: AppUser = AppUser(),
             @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(nullable = false) var product: Product = Product(),
             @Column(nullable = false) var rating: Int = 5,
             @Column(length = 2000) var text: String? = null,
             @Column(nullable = false) var createdAt: Instant = Instant.now(),
             @Column(nullable = false) var approved: Boolean = false)
