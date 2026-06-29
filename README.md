# ParcFlow - Système de Gestion de Parc Informatique

## Présentation

ParcFlow est une application de gestion de parc informatique développée avec **Spring Boot**, **Angular** et **PostgreSQL**. Le projet est entièrement conteneurisé avec **Docker Compose**, ce qui permet de l'exécuter facilement sur n'importe quelle machine sans installer Java, Node.js ou PostgreSQL.

---

# Prérequis

Avant de lancer le projet, assurez-vous d'avoir installé :

* Docker Desktop
* Git

Aucune installation de Java, Maven, Node.js, npm ou PostgreSQL n'est nécessaire.

---

# Cloner le projet

```bash
git clone <url-du-repository>
cd parcsi
```

---

# Configuration

À la racine du projet, créez un fichier **.env** (ou copiez le fichier **.env.example** si celui-ci est fourni).

Complétez les variables suivantes :

```env
POSTGRES_DB=postgres
POSTGRES_USER=postgres
POSTGRES_PASSWORD=123

SPRING_PROFILES_ACTIVE=docker

JWT_SECRET=VOTRE_CLE_SECRETE

MAIL_USERNAME=votre_email@gmail.com
MAIL_PASSWORD=votre_mot_de_passe_application
```

## Description des variables

| Variable               | Description                                         |
| ---------------------- | --------------------------------------------------- |
| POSTGRES_DB            | Nom de la base de données PostgreSQL                |
| POSTGRES_USER          | Nom d'utilisateur PostgreSQL                        |
| POSTGRES_PASSWORD      | Mot de passe PostgreSQL                             |
| SPRING_PROFILES_ACTIVE | Profil Spring utilisé par Docker (laisser `docker`) |
| JWT_SECRET             | Clé secrète utilisée pour signer les tokens JWT     |
| MAIL_USERNAME          | Adresse Gmail utilisée pour l'envoi des emails      |
| MAIL_PASSWORD          | Mot de passe d'application Gmail                    |

> **Important :** N'utilisez pas votre mot de passe Gmail classique. Générez un **mot de passe d'application (App Password)** depuis votre compte Google.

---

# Lancer l'application

Depuis la racine du projet, exécutez :

```bash
docker compose up --build
```

Lors du premier lancement, Docker téléchargera les images nécessaires et construira les conteneurs. Cette opération peut prendre plusieurs minutes.

---

# Accès à l'application

Une fois tous les conteneurs démarrés :

**Frontend**

```
http://localhost:4200
```

**Backend**

```
http://localhost:8080
```

---

# Compte administrateur par défaut

Vous pouvez vous connecter avec les identifiants suivants :

**Email**

```
admin@parcflow.com
```

**Mot de passe**

```
123456
```

---

# Base de données

Une base PostgreSQL est automatiquement créée au démarrage grâce à Docker.

Le script SQL présent dans le dossier **database** est exécuté automatiquement lors de la première initialisation afin de créer la structure de la base et d'insérer les données nécessaires.

Les données sont ensuite conservées dans un volume Docker.

Si vous souhaitez recréer entièrement la base de données :

```bash
docker compose down -v
docker compose up --build
```

---

# Arrêter l'application

Pour arrêter tous les conteneurs :

```bash
docker compose down
```

---

# Technologies utilisées

* Java 21
* Spring Boot 3
* Angular 21
* PostgreSQL 17
* Docker & Docker Compose
* Spring Security (JWT)
* PrimeNG

---

# Développement local

Le projet peut également être exécuté sans Docker.

* **application.properties** est utilisé pour un développement local avec PostgreSQL installé sur votre machine.
* **application-docker.properties** est utilisé automatiquement lorsque l'application est démarrée via Docker Compose grâce au profil **docker**.

---

# Remarques

* Assurez-vous que Docker Desktop est en cours d'exécution avant de lancer le projet.
* Si vous modifiez les variables du fichier **.env**, reconstruisez les conteneurs avec :

```bash
docker compose up --build
```

* En cas de problème avec la base de données, vous pouvez supprimer le volume Docker afin de recréer une base propre :

```bash
docker compose down -v
```
