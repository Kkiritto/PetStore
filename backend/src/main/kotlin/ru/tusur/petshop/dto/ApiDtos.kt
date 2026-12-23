package ru.tusur.petshop.dto

import jakarta.validation.constraints.*
import java.math.BigDecimal
import ru.tusur.petshop.domain.OrderStatus

data class RegisterRequest(@field:NotBlank val fullName: String, @field:Email val email: String, val phone: String?, @field:Size(min = 8) val password: String)
data class LoginRequest(@field:Email val email: String, @field:NotBlank val password: String)
data class AuthResponse(val token: String, val id: Long, val fullName: String, val email: String, val role: String)
data class CategoryRequest(@field:NotBlank val name: String, val description: String?)
data class BrandRequest(@field:NotBlank val name: String, val country: String?, val description: String?)
data class ProductRequest(@field:NotBlank val name: String, val description: String?, @field:DecimalMin("0.01") val price: BigDecimal, @field:Min(0) val stock: Int, val imageUrl: String?, val categoryId: Long, val brandId: Long)
data class CartLine(@field:Positive val productId: Long, @field:Positive val quantity: Int)
data class CheckoutRequest(@field:NotEmpty val items: List<CartLine>)
data class ReviewRequest(@field:Positive val productId: Long, @field:Min(1) @field:Max(5) val rating: Int, val text: String?)
data class StatusRequest(val status: OrderStatus)
