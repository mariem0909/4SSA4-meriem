# 4SSA4-meriem — Projet DevOps

**Module :** DevOps — ESPRIT, classe 4SSA4 — A.U. 2026-2027
**Étudiante :** Meriem
**Application :** « Gestion des projets » (Spring Boot + Angular + MySQL), fournie par l'équipe pédagogique

Ce dépôt met en place une **chaîne DevOps complète** autour de l'application, du code source jusqu'à la livraison continue et la supervision :

```
Développeuse ──push──▶ GitHub ──▶ Jenkins ──▶ Maven (clean, compile, test, package)
                                     │
                                     ├──▶ SonarQube (qualité + couverture JaCoCo)
                                     ├──▶ Docker build ──▶ Docker Hub (push)
                                     └──▶ Docker Compose : MySQL + Spring Boot + Angular
                                                   │
                                     Prometheus ◀──┘ (/actuator/prometheus) ──▶ Grafana
```

Tout tourne dans une VM **Ubuntu 22.04** créée par **Vagrant** (services joignables depuis le PC via `http://localhost:<port>`).

---

## 1. Structure du dépôt

| Chemin | Rôle |
|---|---|
| `backend/` | API REST Spring Boot 4 (Java 17, Maven) + `Dockerfile` |
| `backend/src/test/` | Tests unitaires JUnit 5 / Mockito + config H2 pour les tests |
| `frontend/` | Application Angular + `Dockerfile` multi-étapes + `nginx.conf` |
| `Jenkinsfile` | Pipeline CI/CD : Checkout, Build, Tests, Docker Build, Docker Push (+ options) |
| `docker-compose.yml` | MySQL, backend, frontend, Adminer, Prometheus, Grafana |
| `monitoring/` | Configuration Prometheus + source de données et tableau de bord Grafana |
| `vagrant/` | `Vagrantfile` + `install_devops_tools.sh` (Java, Maven, Docker, Jenkins, SonarQube) |
| `k8s/` | Bonus : déploiement Kubernetes (Minikube) |
| `.env.example` | Variables à copier dans `.env` |

## 2. Conventions de nommage (énoncé)

| Élément | Format demandé | Valeur |
|---|---|---|
| Dépôt Git | `classe_nomEtudiant` | `4SSA4-meriem` |
| Image Docker | `nomprenom_classe_nomProjet` | `meriem-4ssa4-gestionprojets` (backend) et `…-frontend` |

> Docker Hub impose des **minuscules** dans le nom des images.

## 3. Démarrage rapide

### 3.1 Créer la VM

```bash
cd vagrant
vagrant up          # 10-20 min la première fois (installation des outils)
vagrant ssh
```

| Service | URL |
|---|---|
| Jenkins | http://localhost:8080 |
| SonarQube | http://localhost:9000 (admin / admin au premier login) |
| Application (Angular) | http://localhost:4200 |
| API Spring Boot | http://localhost:8089/entreprise/all |
| Santé / métriques | http://localhost:8089/actuator/health — `/actuator/prometheus` |
| Adminer (MySQL) | http://localhost:8082 (serveur `mysql-db`, `devops` / `devops123`) |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 (admin / admin123) |

### 3.2 Commandes Maven (dans la VM, dossier `~/projet/backend`)

```bash
mvn clean            # supprime target/
mvn compile          # compile le code
mvn test             # lance les tests unitaires (base H2, pas besoin de MySQL)
mvn package          # produit target/backend.jar (+ rapport JaCoCo)
mvn install          # copie le JAR dans le dépôt local ~/.m2
mvn sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=VOTRE_TOKEN
```

### 3.3 Lancer toute l'application avec Docker Compose (sans Jenkins)

```bash
cd ~/projet
cp .env.example .env                       # puis mettre votre DOCKERHUB_USER
(cd backend && mvn -B package -DskipTests) # le Dockerfile backend copie target/backend.jar
docker compose -p gestionprojets up -d --build
docker compose -p gestionprojets ps
```

## 4. Configuration de Jenkins (une seule fois)

1. **Plugins** : les plugins suggérés à l'installation suffisent (Pipeline, Git, GitHub, Credentials Binding, Timestamper). Pour les options : *SonarQube Scanner*, *Prometheus metrics* (supervision de Jenkins).
2. **Credentials** (Manage Jenkins › Credentials › System › Global) :
   - `dockerhub-credentials` — *Username with password* : identifiant Docker Hub + **access token** Docker Hub (Read & Write). L'identifiant sert aussi à nommer les images : rien à modifier dans le `Jenkinsfile` ;
   - `sonar-token` (option) — *Secret text* : token généré dans SonarQube (My Account › Security).
3. **SonarQube** (option, Manage Jenkins › System › SonarQube servers) : nom `SonarQube`, URL `http://localhost:9000`, token `sonar-token`.
4. **Job** : New Item › *Pipeline* › *Pipeline script from SCM* › Git › URL du dépôt GitHub › branche `*/main` › Script Path `Jenkinsfile`.

### Étapes du pipeline

Les cinq étapes obligatoires de la mi-validation s'exécutent à chaque build ; les autres s'activent par les paramètres du job (*Build with Parameters*).

| # | Étape | Rôle | Outil |
|---|---|---|---|
| 1 | Checkout | Récupère le code depuis le dépôt Git | Git / GitHub |
| 2 | Build | Compile et construit le JAR (archivé) | Maven |
| 3 | Tests | Exécute les tests unitaires + rapport JUnit | Maven, JUnit 5, Mockito, JaCoCo |
| — | SonarQube *(param. `RUN_SONAR`)* | Analyse de la qualité du code | SonarQube |
| — | Quality Gate *(param. `QUALITY_GATE`)* | Bloque si la qualité est insuffisante | SonarQube webhook |
| 4 | Docker Build | Crée les images à partir des `Dockerfile` | Docker |
| 5 | Docker Push | Publie les images sur Docker Hub | Docker Hub |
| — | Déploiement *(param. `DEPLOY`)* | Lance MySQL + Spring + Angular | Docker Compose |
| — | Test de fumée *(param. `DEPLOY`)* | Vérifie santé, API et frontend | curl |

Déclenchement automatique à chaque push : `githubPush()` (webhook GitHub, Jenkins exposé via ngrok) et, en secours, `pollSCM` toutes les 5 minutes.

## 5. Supervision

- Spring Boot expose ses métriques via **Actuator + Micrometer** (`/actuator/prometheus`).
- **Prometheus** les collecte toutes les 15 s (`monitoring/prometheus/prometheus.yml`), ainsi que celles de Jenkins (`/prometheus`).
- **Grafana** est provisionné automatiquement : source de données Prometheus + tableau de bord « Spring Boot - Gestion des projets » (disponibilité, requêtes/s, temps de réponse, erreurs 5xx, mémoire JVM, CPU, connexions BD).

## 6. Bonus Kubernetes (Minikube)

```bash
minikube start --memory=4096 --cpus=2
kubectl apply -f k8s/
kubectl get pods -n gestionprojets -w
minikube service frontend -n gestionprojets
```

## 7. Modifications apportées au code fourni

- Suppression du dossier dupliqué `backend/backend/`.
- `application.properties` : connexion MySQL paramétrable par variables d'environnement (`DB_HOST`, `DB_USER`…) + Actuator/Prometheus.
- `pom.xml` : Actuator, Micrometer Prometheus, H2 (tests), JaCoCo, plugin Sonar, nom du livrable fixe `backend.jar`.
- Tests unitaires des 4 services (Mockito).
- Frontend : appels API en chemin relatif `/api` (proxy Nginx en Docker, `proxy.conf.json` en développement) au lieu de `http://localhost:8080`.

## 8. API REST (rappel)

| Ressource | Endpoints |
|---|---|
| `/entreprise` | `GET /all`, `GET /get/{id}`, `POST /add`, `PUT /update`, `DELETE /delete/{id}` |
| `/equipe` | idem + `PUT /assign-entreprise/{equipeId}/{entrepriseId}`, `PUT /assign-projet/{equipeId}/{projetId}` |
| `/projet` | `GET /all`, `GET /get/{id}`, `POST /add`, `PUT /update`, `DELETE /delete/{id}` |
| `/projet-detaille` | idem + `PUT /assign-projet/{pdId}/{projetId}` |
