# JAM-RAFT - Configuración de Base de Datos

## 📋 Requisitos Previos

1. **MySQL instalado y corriendo**
2. **Base de datos creada**
3. **Usuario con permisos**

## 🔧 Configuración Rápida

### 1. Configurar MySQL

Abre MySQL y ejecuta:

```sql
-- Crear la base de datos
CREATE DATABASE IF NOT EXISTS jamraft_db;

-- Crear usuario (opcional, puedes usar root)
CREATE USER IF NOT EXISTS 'jamraft_user'@'localhost' IDENTIFIED BY 'tu_password';

-- Dar permisos
GRANT ALL PRIVILEGES ON jamraft_db.* TO 'jamraft_user'@'localhost';
FLUSH PRIVILEGES;

-- Usar la base de datos
USE jamraft_db;

-- Las tablas se crean automáticamente desde schema.sql
```

### 2. Editar Configuración

**Archivo:** `src/main/resources/database.properties`

```properties
# Edita estos valores según tu configuración de MySQL
db.url=jdbc:mysql://localhost:3306/jamraft_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=root
db.password=tu_password_aqui
```

### 3. Compilar y Desplegar

```bash
# Compilar
mvn clean package

# El WAR generado estará en target/jam-raft.war
# Cópialo a tu servidor Tomcat
```

## ⚙️ Configuraciones Comunes

### Opción 1: Usuario Root sin contraseña
```properties
db.user=root
db.password=
```

### Opción 2: Usuario Root con contraseña
```properties
db.user=root
db.password=020320
```

### Opción 3: Usuario personalizado
```properties
db.user=jamraft_user
db.password=mi_password_segura
```

### Opción 4: Base de datos remota
```properties
db.url=jdbc:mysql://192.168.1.100:3306/jamraft_db?useSSL=true&serverTimezone=UTC
db.user=remote_user
db.password=remote_password
```

## 🐛 Solución de Problemas

### Error: "Access denied for user 'root'@'localhost'"

**Solución 1:** Verifica la contraseña en `database.properties`

**Solución 2:** Resetea la contraseña de MySQL:
```bash
# Linux/Mac
sudo mysql
ALTER USER 'root'@'localhost' IDENTIFIED BY '020320';
FLUSH PRIVILEGES;

# Windows
mysql -u root
ALTER USER 'root'@'localhost' IDENTIFIED BY '020320';
FLUSH PRIVILEGES;
```

### Error: "Unknown database 'jamraft_db'"

**Solución:** Crea la base de datos:
```sql
CREATE DATABASE jamraft_db;
```

### Error: "Communications link failure"

**Solución:** 
1. Verifica que MySQL esté corriendo: `systemctl status mysql` (Linux) o Task Manager (Windows)
2. Verifica el puerto en la URL (por defecto: 3306)
3. Verifica el firewall

## 📝 Ubicación de Archivos

- **Código fuente:** `src/main/java/com/jamraft/util/DatabaseUtil.java`
- **Configuración:** `src/main/resources/database.properties`
- **Schema SQL:** `src/main/resources/schema.sql`
- **WAR compilado:** `target/jam-raft.war`

## 🔄 Recompilar después de cambios

Después de editar `database.properties`:

```bash
mvn clean package -DskipTests
```

El archivo `database.properties` se incluye automáticamente en el WAR.

## 🎯 Verificar Conexión

Al iniciar Tomcat, verás en los logs:

```
✓ Database configuration loaded from database.properties
  - URL: jdbc:mysql://localhost:3306/jamraft_db
  - User: root
  - Password: ***
✓ MySQL JDBC Driver loaded successfully
```

Si hay error, verás:

```
ERROR: Failed to connect to database
  - URL: [tu URL]
  - User: [tu usuario]
  - Error: [mensaje de error]
```

