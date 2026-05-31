# Chef's Way (知食煮意)

Chef's Way (知食煮意) is a full-stack recipe knowledge base application featuring a Spring Boot backend and Vue 3 + Ant Design Vue frontend.

## Project Structure

```
chefs_way2/
├── frontend/     # Vue 3 frontend
├── backend/      # Spring Boot backend
└── sql/          # Database scripts
```

## Backend (Spring Boot)

### Tech Stack
- Spring Boot 2.7.2 with Java 1.8
- MyBatis Plus for data access
- MySQL database
- Redis + Caffeine (multi-level caching)
- JWT authentication

### Quick Start

1. Initialize database via scripts in `sql` directory (`initial.sql` etc.)
2. Update application configuration in `backend/src/main/resources/application.yml`
3. Run the application:
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```

## Frontend (Vue 3)

### Tech Stack
- Vue 3 with Composition API
- TypeScript
- Ant Design Vue
- Pinia & Vue Router

### Quick Start

1. Install dependencies:
   ```bash
   cd frontend
   npm install
   ```
2. Start dev server:
   ```bash
   npm run dev
   ```
