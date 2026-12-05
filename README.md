# Sistema Hospitalario JBOROR

## Descripción

Sistema web de gestión hospitalaria desarrollado como proyecto
académico de Ingeniería en Sistemas en la Universidad Mariano
Gálvez de Guatemala, 2026.

El sistema integra 17 casos de uso orientados a la automatización
de procesos administrativos, médicos y operativos.

## Funcionalidades principales

- Registro y administración de pacientes.
- Agendamiento de citas médicas.
- Gestión de usuarios, roles y permisos.
- Administración de sucursales y especialidades.
- Recepción y atención de pacientes.
- Gestión de pagos en línea y presenciales.
- Consultas médicas y recetas.
- Gestión de órdenes y resultados de laboratorio.
- Despacho de medicamentos.
- Control de inventario por sucursal.
- Seguimiento y agenda médica.
- Bitácora de auditoría.
- Dashboard administrativo con gráficas dinámicas.
- Validación de documentos PDF mediante ClamAV.
- Notificaciones por correo electrónico.

## Tecnologías utilizadas

- Java 21
- Spring Boot
- Spring Data JPA
- Hibernate
- PostgreSQL
- Thymeleaf
- Bootstrap 5
- HTML, CSS y JavaScript
- Maven
- Microsoft Azure App Service
- Azure Database for PostgreSQL
- IntelliJ IDEA
- DBeaver
- Git y GitHub

## Arquitectura

- Modelo Vista Controlador (MVC).
- Arquitectura por capas.
- Principios SOLID.
- Control de acceso mediante roles e interceptores.
- Validaciones y reglas de negocio.
- Auditoría de operaciones.
- Control de concurrencia.

## Despliegue

El proyecto fue desplegado en Microsoft Azure mediante
App Service y Azure Database for PostgreSQL.

## Configuración

Variables de entorno para la configuración local:

- DB_PASSWORD
- HOSPITAL_MAIL_USERNAME
- HOSPITAL_MAIL_PASSWORD

Se requiere PostgreSQL y ClamAV para ejecutar las
funcionalidades correspondientes.

Por seguridad, no se incluyen credenciales ni respaldos
de bases de datos.

## Autor

Jose Edy Camey Boror

Estudiante de Ingeniería en Sistemas
Universidad Mariano Gálvez de Guatemala

Proyecto académico - Programación II, 2026.
