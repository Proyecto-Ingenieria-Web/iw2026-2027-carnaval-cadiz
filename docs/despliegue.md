# Despliegue y operaciones (E3.5)

> **Estado a 1 de enero de 2027:** la aplicación está preparada para producción, pero todavía no está desplegada. El apartado 4 describe el entorno previsto; la URL y las medidas reales se añadirán con el issue #49.

## 1. Entornos

| | Desarrollo | Producción |
| :--- | :--- | :--- |
| Perfil de Spring | Ninguno | `prod` |
| Base de datos | H2 en memoria, se vacía al parar | MySQL 8.4 |
| Puerto | 8080 | 5000 |
| Usuarios iniciales | `admin`, `secretaria`, `rep` y `jurado` | Solo `admin` |
| Datos de demostración | Sí | No, salvo que se activen |

## 2. Configuración

Toda la configuración sensible llega por variables de entorno. **Nunca se guarda en el repositorio.**

| Variable | Obligatoria en producción | Uso |
| :--- | :---: | :--- |
| `SPRING_PROFILES_ACTIVE` | Sí | Debe valer `prod` |
| `DB_URL` | Sí | URL JDBC, por ejemplo `jdbc:mysql://servidor:3306/coac` |
| `DB_USERNAME` | Sí | Usuario de la base de datos |
| `DB_PASSWORD` | Sí | Contraseña de la base de datos |
| `COAC_CLAVE_INICIAL` | Sí | Contraseña de los usuarios que se crean en el primer arranque |
| `COAC_DEMO` | No (`false`) | `true` carga los datos y usuarios de demostración |
| `PORT` | No (`5000`) | Puerto de escucha |

Si falta una variable obligatoria, la aplicación no arranca. Es intencionado: se prefiere un fallo visible a funcionar con valores inseguros.

`COAC_CLAVE_INICIAL` y `COAC_DEMO` solo actúan con la base de datos vacía; cambiarlas después no modifica las cuentas existentes.

## 3. Ejecución en local

```bash
export COAC_CLAVE_INICIAL=...    # PowerShell: $env:COAC_CLAVE_INICIAL = "..."
./mvnw spring-boot:run           # Windows: .\mvnw.cmd spring-boot:run
```

La aplicación queda en `http://localhost:8080`. Sin `COAC_CLAVE_INICIAL` se genera una contraseña aleatoria, que aparece en el log al arrancar.

Para generar y ejecutar el JAR:

```bash
./mvnw clean verify
java -jar target/carnaval-cadiz-1.0-SNAPSHOT.jar
```

## 4. Arquitectura de producción prevista

```mermaid
flowchart LR
    usuario["<b>Usuario</b><br/>Navegador"]
    github["<b>GitHub Actions</b><br/>Pruebas y release"]
    subgraph aws["AWS Academy · us-east-1"]
        subgraph eb["Elastic Beanstalk · una instancia"]
            nginx["nginx<br/>puerto 80"]
            app["Aplicación<br/>Corretto 21 · puerto 5000"]
        end
        rds[("RDS MySQL 8.4")]
    end

    usuario -->|"HTTP"| nginx
    nginx --> app
    app -->|"JDBC · 3306"| rds
    github -->|"JAR de la versión"| eb
```

- **Una sola instancia:** las sesiones de Vaadin se guardan en memoria. Con varias harían falta sesiones persistentes en el balanceador.
- **Red:** la base de datos solo debe aceptar conexiones desde la aplicación.
- **Credenciales de AWS:** se guardan como *secrets* de GitHub. Las del Learner Lab caducan con cada sesión y hay que renovarlas.

## 5. Integración y entrega continuas

| Flujo | Se activa con | Qué hace |
| :--- | :--- | :--- |
| `build-and-test.yml` | Pull Request y cambios en `main` | Compila y ejecuta todas las pruebas |
| `release.yml` | Una etiqueta `vX.Y.Z` | Repite las pruebas, genera el JAR y publica la release |
| `deploy.yml` | Manual | **Pendiente (#49).** Desplegará en AWS el JAR de una release |

Para publicar una versión, con `main` actualizado y en verde:

```bash
git tag v0.9.0
git push origin v0.9.0
```

## 6. Comprobación tras desplegar

1. `GET /actuator/health` responde `UP`.
2. El portal público, el calendario y la clasificación se abren sin iniciar sesión.
3. `admin` inicia sesión, cambia su contraseña y crea las cuentas necesarias.
4. Un representante ve solo sus agrupaciones.

## 7. Operación

- **Estado:** `/actuator/health` es público, para que AWS pueda comprobarlo. El detalle y las métricas (`/actuator/metrics`) solo los ve el Administrador.
- **Registro:** los eventos relevantes se escriben en el log con el formato `event=...`:

| Evento | Significado |
| :--- | :--- |
| `acceso_denegado` | Intento de acceder a una agrupación ajena o a la gestión de cuentas |
| `correccion_secretaria` | Secretaría modifica una inscripción fuera de plazo o ya enviada |
| `sesion_revocada` | Se cierra la sesión de una cuenta desactivada o con otro rol |
| `usuario_creado`, `usuario_modificado`, `usuario_activado`, `usuario_desactivado` | Cambios en las cuentas |
| `clave_cambiada`, `clave_restablecida` | Cambios de contraseña |

- **Vuelta atrás:** volver a desplegar el JAR de la release anterior. Si la versión cambió la base de datos, hay que restaurar también la copia previa.
- **Copias de seguridad:** hacer una instantánea de la base de datos antes de cada despliegue.

## 8. Limitaciones conocidas

- El esquema se actualiza con `ddl-auto=update`. Se sustituirá por migraciones versionadas con Flyway (#49).
- El acceso previsto es por HTTP. Para datos reales haría falta HTTPS y marcar la cookie de sesión como `secure`.
- Una base de datos anterior al control de versiones de las entidades (`@Version`) no es compatible: hay que empezar con una vacía.
