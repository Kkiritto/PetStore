package ru.tusur.petshop.web

import jakarta.transaction.Transactional
import jakarta.validation.Valid
import org.springframework.data.domain.Sort
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*
import ru.tusur.petshop.config.SecurityConfig
import ru.tusur.petshop.domain.*
import ru.tusur.petshop.dto.*
import ru.tusur.petshop.repository.*
import java.math.BigDecimal
import java.time.Instant

@RestController
@RequestMapping("/api")
class ApiController(
 private val users: UserRepository, private val categories: CategoryRepository, private val brands: BrandRepository,
 private val products: ProductRepository, private val orders: OrderRepository, private val reviews: ReviewRepository,
 private val encoder: PasswordEncoder, private val security: SecurityConfig
) {
 @GetMapping("/health") fun health() = mapOf("status" to "ok", "service" to "petshop-api")
 @PostMapping("/auth/register") fun register(@Valid @RequestBody r: RegisterRequest): AuthResponse {
  require(!users.existsByEmailIgnoreCase(r.email)) { "Пользователь с таким email уже зарегистрирован" }
  val u=users.save(AppUser(fullName=r.fullName.trim(),email=r.email.lowercase(),phone=r.phone,passwordHash=encoder.encode(r.password)))
  return auth(u)
 }
 @PostMapping("/auth/login") fun login(@Valid @RequestBody r: LoginRequest): AuthResponse {
  val u=users.findByEmailIgnoreCase(r.email) ?: throw IllegalArgumentException("Неверный email или пароль")
  if (!encoder.matches(r.password,u.passwordHash)) throw IllegalArgumentException("Неверный email или пароль")
  return auth(u)
 }
 private fun auth(u: AppUser) = AuthResponse(security.createToken(u.email,u.role.name),u.id!!,u.fullName,u.email,u.role.name)
 private fun productMap(p: Product) = mapOf("id" to p.id,"name" to p.name,"description" to p.description,"price" to p.price,"stock" to p.stock,"imageUrl" to p.imageUrl,"category" to mapOf("id" to p.category.id,"name" to p.category.name),"brand" to mapOf("id" to p.brand.id,"name" to p.brand.name,"country" to p.brand.country))
 private fun orderMap(o: CustomerOrder) = mapOf("id" to o.id,"createdAt" to o.createdAt,"status" to o.status,"total" to o.total,"customer" to mapOf("id" to o.customer.id,"fullName" to o.customer.fullName,"email" to o.customer.email),"items" to o.items.map { mapOf("id" to it.id,"product" to mapOf("id" to it.product.id,"name" to it.product.name),"quantity" to it.quantity,"unitPrice" to it.unitPrice) })
 @GetMapping("/products") fun listProducts(@RequestParam(required=false) q:String?, @RequestParam(required=false) categoryId:Long?, @RequestParam(required=false) brandId:Long?, @RequestParam(required=false) minPrice:BigDecimal?, @RequestParam(required=false) maxPrice:BigDecimal?, @RequestParam(required=false) inStock:Boolean?) = products.findAll(Sort.by("name")).filter { p ->
   (q.isNullOrBlank() || p.name.contains(q, true) || (p.description?.contains(q,true) == true) || p.brand.name.contains(q,true)) &&
   (categoryId==null || p.category.id==categoryId) && (brandId==null || p.brand.id==brandId) &&
   (minPrice==null || p.price>=minPrice) && (maxPrice==null || p.price<=maxPrice) && (inStock!=true || p.stock>0)
 }.map(::productMap)
 @GetMapping("/products/{id}") fun getProduct(@PathVariable id:Long) = productMap(products.findById(id).orElseThrow { NoSuchElementException("Товар не найден") })
 @GetMapping("/categories") fun listCategories()=categories.findAll(Sort.by("name"))
 @GetMapping("/brands") fun listBrands()=brands.findAll(Sort.by("name"))
 @GetMapping("/products/{id}/reviews") fun productReviews(@PathVariable id:Long)=reviews.findAllByProductIdAndApprovedTrueOrderByCreatedAtDesc(id).map { reviewMap(it) }
 private fun reviewMap(r:Review)=mapOf("id" to r.id,"rating" to r.rating,"text" to r.text,"createdAt" to r.createdAt,"customerName" to r.customer.fullName,"product" to mapOf("id" to r.product.id,"name" to r.product.name),"approved" to r.approved)
 private fun current(auth:Authentication)=users.findByEmailIgnoreCase(auth.name) ?: throw NoSuchElementException("Пользователь не найден")
 @PostMapping("/orders") @Transactional fun checkout(@Valid @RequestBody req:CheckoutRequest, auth:Authentication):Any {
  val customer=current(auth); val order=CustomerOrder(customer=customer)
  req.items.forEach { line ->
   val p=products.findById(line.productId).orElseThrow { NoSuchElementException("Товар #${line.productId} не найден") }
   require(line.quantity <= p.stock) { "Недостаточно товара «${p.name}» на складе" }
   p.stock-=line.quantity
   order.items.add(OrderItem(order=order,product=p,quantity=line.quantity,unitPrice=p.price))
   order.total=order.total.add(p.price.multiply(BigDecimal(line.quantity)))
  }
  return orderMap(orders.save(order))
 }
 @GetMapping("/orders/my") fun myOrders(auth:Authentication)=orders.findAllByCustomerIdOrderByCreatedAtDesc(current(auth).id!!).map(::orderMap)
 @PostMapping("/reviews") fun addReview(@Valid @RequestBody req:ReviewRequest,auth:Authentication):Any {
  val r=reviews.save(Review(customer=current(auth),product=products.findById(req.productId).orElseThrow(),rating=req.rating,text=req.text,createdAt=Instant.now()))
  return mapOf("message" to "Отзыв отправлен на модерацию", "id" to r.id)
 }
 @GetMapping("/admin/users") @PreAuthorize("hasRole('ADMIN')") fun allUsers()=users.findAll(Sort.by("id")).map { mapOf("id" to it.id,"fullName" to it.fullName,"email" to it.email,"phone" to it.phone,"role" to it.role) }
 @PutMapping("/admin/users/{id}/role") @PreAuthorize("hasRole('ADMIN')") fun setRole(@PathVariable id:Long,@RequestParam role:UserRole):Any { val u=users.findById(id).orElseThrow();u.role=role;users.save(u);return mapOf("id" to u.id,"role" to u.role) }
 @PostMapping("/admin/categories") @PreAuthorize("hasRole('ADMIN')") fun createCategory(@RequestBody r:CategoryRequest)=categories.save(Category(name=r.name,description=r.description))
 @PutMapping("/admin/categories/{id}") @PreAuthorize("hasRole('ADMIN')") fun updateCategory(@PathVariable id:Long,@RequestBody r:CategoryRequest):Category { val c=categories.findById(id).orElseThrow();c.name=r.name;c.description=r.description;return categories.save(c) }
 @DeleteMapping("/admin/categories/{id}") @PreAuthorize("hasRole('ADMIN')") fun deleteCategory(@PathVariable id:Long):Any { categories.deleteById(id);return mapOf("deleted" to true) }
 @PostMapping("/admin/brands") @PreAuthorize("hasRole('ADMIN')") fun createBrand(@RequestBody r:BrandRequest)=brands.save(Brand(name=r.name,country=r.country,description=r.description))
 @PutMapping("/admin/brands/{id}") @PreAuthorize("hasRole('ADMIN')") fun updateBrand(@PathVariable id:Long,@RequestBody r:BrandRequest):Brand { val b=brands.findById(id).orElseThrow();b.name=r.name;b.country=r.country;b.description=r.description;return brands.save(b) }
 @DeleteMapping("/admin/brands/{id}") @PreAuthorize("hasRole('ADMIN')") fun deleteBrand(@PathVariable id:Long):Any { brands.deleteById(id);return mapOf("deleted" to true) }
 @PostMapping("/admin/products") @PreAuthorize("hasRole('ADMIN')") fun createProduct(@Valid @RequestBody r:ProductRequest)=productMap(products.save(toProduct(r)))
 @PutMapping("/admin/products/{id}") @PreAuthorize("hasRole('ADMIN')") fun updateProduct(@PathVariable id:Long,@Valid @RequestBody r:ProductRequest):Any { val p=toProduct(r);p.id=id;return productMap(products.save(p)) }
 private fun toProduct(r:ProductRequest)=Product(name=r.name,description=r.description,price=r.price,stock=r.stock,imageUrl=r.imageUrl,category=categories.findById(r.categoryId).orElseThrow { NoSuchElementException("Категория не найдена") },brand=brands.findById(r.brandId).orElseThrow { NoSuchElementException("Бренд не найден") })
 @DeleteMapping("/admin/products/{id}") @PreAuthorize("hasRole('ADMIN')") fun deleteProduct(@PathVariable id:Long):Any { products.deleteById(id);return mapOf("deleted" to true) }
 @GetMapping("/admin/orders") @PreAuthorize("hasRole('ADMIN')") fun allOrders()=orders.findAll(Sort.by(Sort.Direction.DESC,"createdAt")).map(::orderMap)
 @PatchMapping("/admin/orders/{id}/status") @PreAuthorize("hasRole('ADMIN')") fun status(@PathVariable id:Long,@RequestBody r:StatusRequest):Any { val o=orders.findById(id).orElseThrow();o.status=r.status;return orderMap(orders.save(o)) }
 @GetMapping("/admin/reviews") @PreAuthorize("hasRole('ADMIN')") fun allReviews()=reviews.findAll(Sort.by(Sort.Direction.DESC,"createdAt")).map(::reviewMap)
 @PatchMapping("/admin/reviews/{id}/moderate") @PreAuthorize("hasRole('ADMIN')") fun moderate(@PathVariable id:Long,@RequestParam approved:Boolean):Any { val r=reviews.findById(id).orElseThrow();r.approved=approved;reviews.save(r);return reviewMap(r) }
 @GetMapping("/admin/reports/sales.csv") @PreAuthorize("hasRole('ADMIN')") fun salesCsv():ResponseEntity<String> {
  val rows=orders.findAll().joinToString("\n") { "${it.id},${it.createdAt},${it.status},${it.total},${it.customer.email}" }
  return csv("id,date,status,total,email\n$rows","sales.csv")
 }
 @GetMapping("/admin/reports/stock.csv") @PreAuthorize("hasRole('ADMIN')") fun stockCsv():ResponseEntity<String> { val rows=products.findAll().joinToString("\n") { "${it.id},\"${it.name.replace("\"","\"\"")}\",${it.stock},${it.price}" };return csv("id,name,stock,price\n$rows","stock.csv") }
 @GetMapping("/admin/reports/customers.csv") @PreAuthorize("hasRole('ADMIN')") fun customersCsv():ResponseEntity<String> { val rows=users.findAll().filter{it.role==UserRole.CLIENT}.joinToString("\n"){ "${it.id},\"${it.fullName}\",${it.email},${it.phone.orEmpty()}" };return csv("id,name,email,phone\n$rows","customers.csv") }
 @GetMapping("/admin/reports/sales.pdf") @PreAuthorize("hasRole('ADMIN')") fun salesPdf():ResponseEntity<ByteArray> = pdf("Отчёт по продажам", orders.findAll().map { "Заказ №${it.id} | ${it.createdAt} | ${it.status} | ${it.total} руб. | ${it.customer.email}" }, "sales.pdf")
 @GetMapping("/admin/reports/stock.pdf") @PreAuthorize("hasRole('ADMIN')") fun stockPdf():ResponseEntity<ByteArray> = pdf("Отчёт по остаткам товаров", products.findAll().map { "${it.name} | остаток: ${it.stock} | цена: ${it.price} руб." }, "stock.pdf")
 @GetMapping("/admin/reports/customers.pdf") @PreAuthorize("hasRole('ADMIN')") fun customersPdf():ResponseEntity<ByteArray> = pdf("Отчёт по клиентам", users.findAll().filter { it.role==UserRole.CLIENT }.map { "${it.fullName} | ${it.email} | ${it.phone.orEmpty()}" }, "customers.pdf")
 private fun pdf(title:String, rows:List<String>, filename:String):ResponseEntity<ByteArray> {
  val document=org.apache.pdfbox.pdmodel.PDDocument()
  val font=org.apache.pdfbox.pdmodel.font.PDType0Font.load(document, javaClass.getResourceAsStream("/fonts/DejaVuSans.ttf")!!)
  val lines=listOf(title,"Сформировано: ${Instant.now()}","Записей: ${rows.size}","") + if(rows.isEmpty()) listOf("Данные отсутствуют") else rows
  var page=org.apache.pdfbox.pdmodel.PDPage(org.apache.pdfbox.pdmodel.common.PDRectangle.A4); document.addPage(page)
  var stream=org.apache.pdfbox.pdmodel.PDPageContentStream(document,page)
  stream.beginText();stream.setFont(font,10f);stream.setLeading(16f);stream.newLineAtOffset(42f,790f)
  lines.forEachIndexed { index,line ->
   if(index==0) stream.setFont(font,16f) else if(index==1) stream.setFont(font,9f) else stream.setFont(font,10f)
   val safe=line.replace("\\n"," ").take(110)
   stream.showText(safe);stream.newLine()
   if(index>0 && index%43==0) { stream.endText();stream.close();page=org.apache.pdfbox.pdmodel.PDPage(org.apache.pdfbox.pdmodel.common.PDRectangle.A4);document.addPage(page);stream=org.apache.pdfbox.pdmodel.PDPageContentStream(document,page);stream.beginText();stream.setFont(font,10f);stream.setLeading(16f);stream.newLineAtOffset(42f,790f) }
  }
  stream.endText();stream.close();val output=java.io.ByteArrayOutputStream();document.save(output);document.close()
  return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"$filename\"").contentType(MediaType.APPLICATION_PDF).body(output.toByteArray())
 }
 private fun csv(text:String,name:String)=ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"$name\"").contentType(MediaType.parseMediaType("text/csv; charset=UTF-8")).body("\uFEFF$text")
}
@RestControllerAdvice
class ErrorHandler {
 @ExceptionHandler(IllegalArgumentException::class) fun bad(e:IllegalArgumentException)=ResponseEntity.badRequest().body(mapOf("error" to (e.message ?: "Некорректный запрос")))
 @ExceptionHandler(NoSuchElementException::class) fun missing(e:NoSuchElementException)=ResponseEntity.status(404).body(mapOf("error" to (e.message ?: "Не найдено")))
 @ExceptionHandler(Exception::class) fun other(e:Exception):ResponseEntity<Map<String,String>> { e.printStackTrace();return ResponseEntity.status(500).body(mapOf("error" to (e.message ?: "Внутренняя ошибка сервера"))) }
}
