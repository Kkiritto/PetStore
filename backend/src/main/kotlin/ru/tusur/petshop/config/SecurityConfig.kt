package ru.tusur.petshop.config

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.filter.OncePerRequestFilter
import ru.tusur.petshop.repository.UserRepository
import java.nio.charset.StandardCharsets
import javax.crypto.SecretKey

@Configuration @EnableMethodSecurity
class SecurityConfig(
    @Value("\${app.jwt-secret}") secret: String,
    @Value("\${app.jwt-expiration-ms}") private val expiration: Long,
    private val users: UserRepository
) {
    private val key: SecretKey = Keys.hmacShaKeyFor(secret.toByteArray(StandardCharsets.UTF_8))
    fun createToken(email: String, role: String): String = Jwts.builder().subject(email).claim("role", role).issuedAt(java.util.Date()).expiration(java.util.Date(System.currentTimeMillis() + expiration)).signWith(key).compact()
    @Bean fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()
    @Bean fun filterChain(http: HttpSecurity): SecurityFilterChain {
        http.csrf { it.disable() }.cors { }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { it.requestMatchers("/api/auth/**", "/api/products/**", "/api/categories", "/api/brands", "/api/health").permitAll().anyRequest().authenticated() }
            .addFilterBefore(JwtFilter(key, users), UsernamePasswordAuthenticationFilter::class.java)
        return http.build()
    }
}
class JwtFilter(private val key: SecretKey, private val users: UserRepository) : OncePerRequestFilter() {
    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val token = request.getHeader("Authorization")?.removePrefix("Bearer ")
        if (!token.isNullOrBlank()) try {
            val email = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).payload.subject
            val user = users.findByEmailIgnoreCase(email)
            if (user != null) {
                val auth = UsernamePasswordAuthenticationToken(email, null, listOf(SimpleGrantedAuthority("ROLE_${user.role.name}")))
                org.springframework.security.core.context.SecurityContextHolder.getContext().authentication = auth
            }
        } catch (_: Exception) { }
        chain.doFilter(request, response)
    }
}
