# Despliegue y operaciones (E3.5)

> **Estado a 1 de enero de 2027:** la versión `v0.9.0` se desplegó y comprobó en AWS, en `http://coac-prod.eba-hpztmw7z.us-east-1.elasticbeanstalk.com`. La web solo responde con el laboratorio de AWS Academy iniciado.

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
| `DB_URL` | Sí | URL JDBC, por ejemplo `jdbc:mysql://servidor:3306/coac?sslMode=REQUIRED` |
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
java -jar target/carnaval-cadiz-1.0.0.jar
```

## 4. Arquitectura de producción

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
| `deploy.yml` | Manual, indicando la etiqueta | Despliega en AWS el JAR de esa release y comprueba la versión y el estado |

Para publicar una versión, con `main` actualizado y en verde:

```bash
git tag v1.0.0
git push origin v1.0.0
```

`build-and-test.yml` arranca un MySQL 8.4 desechable, de modo que cada Pull Request comprueba también las migraciones.

### Cambios en la base de datos

Flyway aplica al arrancar los scripts de `src/main/resources/db/migration` que falten, en orden, y Hibernate comprueba que el esquema coincide con las entidades. Si no coincide, la aplicación no arranca.

Para cambiar una entidad hay que añadir un script nuevo (`V2__descripcion.sql`). Uno ya aplicado nunca se modifica, porque Flyway detecta el cambio y detiene el arranque.

## 6. Puesta en marcha en AWS

Se hace una vez, desde la consola del Learner Lab, en la región `us-east-1`. Las contraseñas se eligen en ese momento y no se anotan en el repositorio.

**1. Base de datos (RDS)**

1. *RDS → Create database → Standard create → MySQL 8.4*, con la plantilla más económica y la instancia más pequeña (`db.t4g.micro`).
2. Elegir el usuario y la contraseña maestros, **Public access: No** y un grupo de seguridad nuevo, `coac-bd`.
3. En *Additional configuration*, **Initial database name: `coac`**. Si se omitió, basta con añadir `&createDatabaseIfNotExist=true` al final de `DB_URL`; así se hizo en el entorno actual.
4. Al terminar, copiar el *endpoint*.

**2. Aplicación (Elastic Beanstalk)**

1. *Create application*: nombre `coac`, entorno web, plataforma **Java · Corretto 21** y la aplicación de ejemplo.
2. Configuración **Single instance**, con `LabRole` como rol de servicio y `LabInstanceProfile` como perfil de la instancia, que son los que ofrece el Learner Lab.
3. Usar la misma red (VPC) que la base de datos las subredes de **us-east-1a** y **us-east-1b**, dirección IP pública y solo el tipo `t3.small` (2 GB de memoria). Hay que quitar `t3.micro`, que aparece por defecto, y las demás zonas, porque alguna puede no ofrecer instancias `t3`.
4. En las propiedades del entorno, añadir `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `COAC_CLAVE_INICIAL` y, para la defensa, `COAC_DEMO=true`. Las tres que ya aparecen (`M2_HOME`, `M2` y `GRADLE_HOME`) se dejan como están.
5. Desactivar las actualizaciones administradas, para que AWS no reinicie el entorno por su cuenta.

**3. Conexión entre ambas**

En el grupo de seguridad `coac-bd`, dejar una única regla de entrada: MySQL (3306) desde el grupo de seguridad de la instancia de Elastic Beanstalk.

**4. Despliegue**

1. En GitHub, *Settings → Secrets and variables → Actions*, crear las variables `EB_APPLICATION` y `EB_ENVIRONMENT` con los nombres de la aplicación y del entorno.
2. En el mismo lugar, crear los *secrets* `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` y `AWS_SESSION_TOKEN` con los valores de *AWS Details* del Learner Lab. **Hay que renovarlos en cada sesión del laboratorio.**
3. Publicar una release (apartado 5) y ejecutar *Actions → Deploy → Run workflow* con su etiqueta.

El primer despliegue (`v0.9.0`) se hizo a mano, subiendo el JAR de la release con *Cargar e implementar* en Elastic Beanstalk. `deploy.yml` todavía no se ha ejecutado contra AWS.

### Apagado y encendido

El laboratorio detiene la aplicación al acabar la sesión. Para no gastar saldo, conviene detener también la base de datos: *RDS → coac-bd → Acciones → Detener temporalmente*. AWS la vuelve a iniciar a los 7 días.

Para volver a encenderlo, en este orden:

1. *Start Lab* en AWS Academy.
2. Iniciar `coac-bd` en RDS y esperar a *Disponible*: la aplicación no arranca sin ella.
3. Si la web da error, *Elastic Beanstalk → Acciones → Reiniciar los servidores de aplicaciones*.

**Nunca se debe usar *Reset***, porque borra todo el entorno.

## 7. Comprobación tras desplegar

1. `GET /actuator/health` responde `UP`.
2. El portal público, el calendario y la clasificación se abren sin iniciar sesión.
3. `admin` inicia sesión, cambia su contraseña y crea las cuentas necesarias.
4. Un representante ve solo sus agrupaciones.

Comprobado el 1 de enero de 2027 con `v0.9.0`, desde fuera de AWS:

| Comprobación | Resultado |
| :--- | :--- |
| `/actuator/health` | `UP` |
| Portal, calendario, clasificación, archivo e inicio de sesión | Responden 200 en 0,24-0,27 s (una petición a cada página) |
| `/usuarios`, `/catalogacion` y `/actuator/metrics` sin iniciar sesión | Redirigen al inicio de sesión |
| Datos de demostración en MySQL | Visibles en el portal |

## 8. Operación

- **Estado:** `/actuator/health` es público, para que AWS pueda comprobarlo. El detalle y las métricas (`/actuator/metrics`) solo los ve el Administrador.
- **Registro:** los eventos relevantes se escriben en el log con el formato `event=...`:

| Evento | Significado |
| :--- | :--- |
| `acceso_denegado` | Intento de acceder a una agrupación ajena o a la gestión de cuentas o del archivo |
| `correccion_secretaria` | Secretaría modifica una inscripción fuera de plazo o ya enviada |
| `sesion_revocada` | Se cierra la sesión de una cuenta desactivada o con otro rol |
| `archivo_agrupacion`, `archivo_premio`, `archivo_material_agregado`, `archivo_material_eliminado` | Cambios en el archivo histórico |
| `usuario_creado`, `usuario_modificado`, `usuario_activado`, `usuario_desactivado` | Cambios en las cuentas |
| `clave_cambiada`, `clave_restablecida` | Cambios de contraseña |

- **Vuelta atrás:** volver a desplegar el JAR de la release anterior. Si la versión cambió la base de datos, hay que restaurar también la copia previa.
- **Copias de seguridad:** hacer una instantánea de la base de datos antes de cada despliegue.

## 9. Limitaciones conocidas

- La aplicación usa el usuario maestro de la base de datos. Con datos reales convendría crear uno con menos permisos.
- El acceso previsto es por HTTP. Para datos reales haría falta HTTPS y marcar la cookie de sesión como `secure`.
- La primera migración necesita una base de datos vacía: no adopta una creada antes de usar Flyway.
