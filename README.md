# iw2026-2027-carnaval-cadiz

## Gestión del Concurso y Archivo Histórico del Carnaval de Cádiz
Plataforma web de código abierto desarrollada en el marco de la asignatura **Ingeniería Web** (Grado en Ingeniería Informática, Universidad de Cádiz, curso 2026/2027).

### Descripción
El sistema consta de dos áreas principales:
- **Front-office:** Portal público (`/` y `/portal`) para aficionados, prensa e investigadores con información de la edición en curso, fichas públicas de agrupaciones, calendario de sesiones y clasificación oficial publicada.
- **Back-office:** Herramientas internas de gestión para Secretaría, jurado y representantes de agrupaciones (ediciones, fases, inscripciones, revisión, sorteo, sesiones y puntuaciones con control de visibilidad RN-09).

## Equipo de desarrollo
- **[Juan Manuel Corchado Monje]** (`@JuanCorchaMon`) — Product Owner y desarrollo
- **[José María Fernández Salcedo]** (`@JosemaFersal`) — Scrum Master y desarrollo

### Stack Tecnológico
- **Backend:** Java 21, Spring Boot 3.x, Spring Data JPA, Spring Security
- **Frontend:** Vaadin 24 (Flow)
- **Base de datos:** H2 (desarrollo/pruebas) y MySQL 8.4 (producción)
- **Construcción y CI/CD:** Apache Maven (`./mvnw`) y GitHub Actions

### Arranque rápido en local
```bash
git clone [https://github.com/Proyecto-Ingenieria-Web/iw2026-2027-carnaval-cadiz.git](https://github.com/Proyecto-Ingenieria-Web/iw2026-2027-carnaval-cadiz.git)
cd iw2026-2027-carnaval-cadiz
./mvnw spring-boot:run

