# AtaCase

Small brokerage-style demo. You can **create/list/cancel** orders, view **assets**, and (as ADMIN) **match** an order.

---

## Why these choices

- **Funds/Share Blocking (`usableSize`)**  
  Block on **create**, release on **cancel**, finalize on **match**. It prevents overdrafts and keeps flows easy to reason about.
- **Security**  
  HTTP Basic fits the scope. Even for in-memory users I use **BCrypt** so the habit translates to a real DB. App is **stateless**.
- **Consistency**  
  Critical flows are `@Transactional`. `@Version` on `Asset` gives optimistic locking; optional pessimistic locks are available for heavier concurrency.
- **Error Semantics**  
  Business rules → **422**, validation → **400**, access → **403**. Keeps client handling predictable.

---

## Tech Stack

- Java 17, Spring Boot 3
- Spring Data JPA (H2 in-memory)
- Spring Security (Basic + BCrypt)
- OpenAPI / Swagger UI

---

## Project Structure 

src/main/java/com/ataCase
├─ config/
│  ├─ DataLoader.java           
│  ├─ OpenApiConfig.java       
│  └─ SecurityConfig.java      
├─ controller/
│  ├─ AdminController.java      
│  └─ OrderController.java     
├─ exception/
│  ├─ BusinessException.java    
│  └─ GlobalExceptionHandler.java 
├─ model/
│  ├─ dto/
│  │  ├─ request/
│  │  │  └─ OrderCreateRequest.java  
│  │  └─ response/
│  │     └─ OrderResponse.java      
│  ├─ entity/
│  │  ├─ Asset.java             
│  │  └─ Order.java            
│  └─ enums/
│     ├─ OrderSide.java         
│     └─ OrderStatus.java      
├─ repository/
│  ├─ AssetRepository.java      
│  └─ OrderRepository.java     
└─ service/
   ├─ AssetService.java     
   ├─ OrderService.java       
   └─ impl/
      ├─ AssetServiceImpl.java 
      └─ OrderServiceImpl.java 

src/main/resources
├─ application.yml              
└─ templates/                  

src/test/java/com/ataCase
├─ AtaCaseApplicationTests.java 
└─ service/
   └─ OrderServiceTests.java    
