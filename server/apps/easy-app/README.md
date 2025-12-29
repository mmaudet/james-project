# James Easy

**James Easy** is a simplified, all-in-one Apache James mail server distribution designed for easy deployment and administration. It combines the power of Apache James with a modern web-based administration interface, automatic TLS certificate management, and sensible defaults.

## Features

### Mail Server
- **SMTP** (ports 25, 465, 587) - Send and receive emails
- **IMAP** (ports 143, 993) - Access mailboxes
- **POP3** (ports 110, 995) - Download emails
- **ManageSieve** (port 4190) - Manage email filters

### Web Administration UI
A modern React-based administration interface accessible at `http://localhost:8000/admin/`:

- **Dashboard** - Server overview with health status and statistics
- **Domains** - Manage email domains with DNS configuration helper
- **Users** - Create/delete users, manage passwords, quotas, and aliases
- **Queues** - Monitor and manage mail queues
- **Logs** - Real-time server log viewer with filtering
- **Settings** - Server configuration

### Security
- **ACME/Let's Encrypt** - Automatic TLS certificate provisioning and renewal
- **OAuth2/OIDC** - JWT-based authentication support with user provisioning
- **Non-root container** - Runs as unprivileged user (UID 1000) for security

### Storage
- **H2 Database** - Embedded database for simple deployments (default)
- **PostgreSQL** - External database support for production

## Quick Start

### Using Docker Compose (Recommended)

1. Create a directory for your deployment:
```bash
mkdir james-easy && cd james-easy
```

2. Create a `docker-compose.yml`:
```yaml
version: '3.8'

services:
  james:
    image: apache/james:easy-latest
    container_name: james-easy
    hostname: mail.example.com
    environment:
      JAMES_DOMAIN: example.com
      JAMES_HOSTNAME: mail.example.com
      ACME_ENABLED: "false"
      WEBADMIN_ADMIN_PASSWORD: changeme
    ports:
      - "25:25"      # SMTP
      - "143:143"    # IMAP
      - "465:465"    # SMTPS
      - "587:587"    # Submission
      - "993:993"    # IMAPS
      - "8000:8000"  # WebAdmin
    volumes:
      - james-data:/var/james
      - james-logs:/logs
    restart: unless-stopped

volumes:
  james-data:
  james-logs:
```

3. Start the server:
```bash
docker-compose up -d
```

4. Access the WebAdmin UI at http://localhost:8000/admin/
   - Username: `admin`
   - Password: value of `WEBADMIN_ADMIN_PASSWORD` (default: `admin`)

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `JAMES_DOMAIN` | Primary email domain | `example.com` |
| `JAMES_HOSTNAME` | Server hostname (FQDN) | `mail.example.com` |
| `ACME_ENABLED` | Enable Let's Encrypt TLS | `false` |
| `ACME_EMAIL` | Email for ACME notifications | (none) |
| `WEBADMIN_ADMIN_PASSWORD` | Admin password for WebAdmin | `admin` |

### Enabling ACME/Let's Encrypt

For automatic TLS certificates:

```yaml
environment:
  ACME_ENABLED: "true"
  ACME_EMAIL: admin@example.com
ports:
  - "80:80"  # Required for ACME HTTP-01 challenge
```

**Requirements:**
- Port 80 must be accessible from the internet
- DNS must point to your server
- Valid email address for notifications

## Production Deployment

### Using PostgreSQL

For production, use an external PostgreSQL database:

```yaml
version: '3.8'

services:
  james:
    image: apache/james:easy-latest
    environment:
      JAMES_DOMAIN: example.com
      JAMES_HOSTNAME: mail.example.com
      DATABASE_DRIVER: postgresql
      DATABASE_URL: jdbc:postgresql://postgres:5432/james
      DATABASE_USERNAME: james
      DATABASE_PASSWORD: secret
    depends_on:
      - postgres
    # ... ports and volumes

  postgres:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB: james
      POSTGRES_USER: james
      POSTGRES_PASSWORD: secret
    volumes:
      - postgres-data:/var/lib/postgresql/data

volumes:
  james-data:
  james-logs:
  postgres-data:
```

### DNS Configuration

Configure your DNS records:

| Type | Name | Value |
|------|------|-------|
| A | mail.example.com | Your server IP |
| MX | example.com | mail.example.com (priority 10) |
| TXT | example.com | v=spf1 mx -all |

## Contributing

### Prerequisites

- Java 21 (Eclipse Temurin recommended)
- Maven 3.9+
- Node.js 18+ and npm
- Docker

### Building from Source

1. Clone the repository:
```bash
git clone https://github.com/apache/james-project.git
cd james-project
git checkout james-easy
```

2. Build the base Docker image (required for local development):
```bash
cd server/apps/easy-app
docker build -t james-base:21-jre-alpine -f src/main/docker/Dockerfile.base .
```

3. Build the WebAdmin UI:
```bash
cd server/protocols/webadmin/webadmin-ui
npm install
npm run build
```

4. Build the James modules:
```bash
cd server/apps/easy-app
mvn clean install -DskipTests
```

5. Build the Docker image:
```bash
mvn compile jib:dockerBuild -DskipTests
```

6. Run locally:
```bash
docker-compose up -d
```

### Development Workflow

#### WebAdmin UI Development

For frontend development with hot reload:

```bash
cd server/protocols/webadmin/webadmin-ui

# Install dependencies
npm install

# Start development server (proxies API to running James instance)
npm run dev
```

The dev server runs at http://localhost:5173/admin/ and proxies API calls to http://localhost:8000.

#### Backend Development

1. Start James in Docker for the database and mail services
2. Make changes to Java code
3. Rebuild and restart:
```bash
mvn compile jib:dockerBuild -DskipTests
docker-compose down && docker-compose up -d
```

### Project Structure

```
server/apps/easy-app/
├── src/main/java/          # Main application code
├── src/main/docker/        # Docker base image
├── src/main/scripts/       # Entrypoint scripts
├── sample-configuration/   # Default configuration files
├── docker-compose.yml      # Development compose file
└── pom.xml

server/protocols/webadmin/
├── webadmin-ui/            # React frontend
│   ├── src/
│   │   ├── api/            # API client
│   │   ├── components/     # React components
│   │   ├── hooks/          # Custom hooks
│   │   ├── pages/          # Page components
│   │   └── types/          # TypeScript types
│   └── package.json
└── webadmin-ui-server/     # Backend routes for UI
```

### Running Tests

```bash
# Backend tests
mvn test -pl :james-server-easy-app

# Frontend tests
cd server/protocols/webadmin/webadmin-ui
npm test
```

## Architecture

James Easy is built on:

- **Apache James** - Core mail server
- **Guice** - Dependency injection
- **H2/PostgreSQL** - Database storage
- **React 18** - WebAdmin UI
- **Spark Java** - WebAdmin API server
- **Jib** - Docker image building

### Module Dependencies

```
james-server-easy-app
├── james-server-guice-*          # Guice modules
├── james-server-protocols-*      # SMTP, IMAP, POP3
├── james-server-webadmin-*       # WebAdmin API
├── james-server-webadmin-ui      # React UI assets
├── james-server-webadmin-ui-server  # UI routes
├── james-server-protocols-acme   # ACME/Let's Encrypt
└── james-server-jwt              # OAuth/JWT support
```

## License

Apache License 2.0 - See [LICENSE](../../LICENSE) for details.

## Support

- **Documentation**: https://james.apache.org/
- **Mailing List**: server-user@james.apache.org
- **Issues**: https://github.com/apache/james-project/issues
