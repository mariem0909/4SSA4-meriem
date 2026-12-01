#!/usr/bin/env bash
# =====================================================================
#  install_devops_tools.sh - Projet DevOps 4SSA4 (Meriem)
#  Installe sur Ubuntu 22.04 : Git, Java 17 + 21, Maven 3.9, Docker + Compose,
#  Jenkins (LTS) et lance SonarQube dans un conteneur.
#  Exécuté automatiquement par "vagrant up" (ou à la main : sudo bash install_devops_tools.sh)
# =====================================================================
set -euo pipefail
export DEBIAN_FRONTEND=noninteractive

MAVEN_VERSION="3.9.16"
ARCH="$(dpkg --print-architecture)"

echo "==> [1/7] Mise à jour du système et outils de base"
apt-get update -y
apt-get install -y curl wget git unzip ca-certificates gnupg lsb-release fontconfig

echo "==> [2/7] Java 17 (projet) + Java 21 (Jenkins)"
apt-get install -y openjdk-17-jdk openjdk-21-jdk
update-alternatives --set java  "/usr/lib/jvm/java-21-openjdk-${ARCH}/bin/java"
update-alternatives --set javac "/usr/lib/jvm/java-21-openjdk-${ARCH}/bin/javac"
java -version

echo "==> [3/7] Maven ${MAVEN_VERSION}"
if [ ! -d "/opt/apache-maven-${MAVEN_VERSION}" ]; then
  wget -q "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" -O /tmp/maven.tar.gz
  tar -xzf /tmp/maven.tar.gz -C /opt
  rm -f /tmp/maven.tar.gz
fi
ln -sfn "/opt/apache-maven-${MAVEN_VERSION}" /opt/maven
ln -sfn /opt/maven/bin/mvn /usr/local/bin/mvn
mvn -version

echo "==> [4/7] Docker Engine + Docker Compose (dépôt officiel Docker)"
if ! command -v docker >/dev/null 2>&1; then
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  chmod a+r /etc/apt/keyrings/docker.asc
  echo "deb [arch=${ARCH} signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(lsb_release -cs) stable" \
    > /etc/apt/sources.list.d/docker.list
  apt-get update -y
  apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
fi
systemctl enable --now docker
usermod -aG docker vagrant
docker --version
docker compose version

echo "==> [5/7] Jenkins LTS (clé de signature 2026)"
if ! command -v jenkins >/dev/null 2>&1 && [ ! -f /usr/share/java/jenkins.war ]; then
  install -m 0755 -d /etc/apt/keyrings
  wget -q -O /etc/apt/keyrings/jenkins-keyring.asc https://pkg.jenkins.io/debian-stable/jenkins.io-2026.key
  echo "deb [signed-by=/etc/apt/keyrings/jenkins-keyring.asc] https://pkg.jenkins.io/debian-stable binary/" \
    > /etc/apt/sources.list.d/jenkins.list
  apt-get update -y
  apt-get install -y jenkins
fi
# Jenkins doit pouvoir lancer des commandes docker
usermod -aG docker jenkins
systemctl enable jenkins
systemctl restart jenkins

echo "==> [6/7] Réglage noyau pour SonarQube (Elasticsearch)"
sysctl -w vm.max_map_count=524288
sysctl -w fs.file-max=131072
cat > /etc/sysctl.d/99-sonarqube.conf <<EOF
vm.max_map_count=524288
fs.file-max=131072
EOF

echo "==> [7/7] SonarQube Community Build (conteneur Docker, port 9000)"
if ! docker ps -a --format '{{.Names}}' | grep -qx sonarqube; then
  docker run -d --name sonarqube --restart unless-stopped \
    -p 9000:9000 \
    -v sonarqube_data:/opt/sonarqube/data \
    -v sonarqube_extensions:/opt/sonarqube/extensions \
    -v sonarqube_logs:/opt/sonarqube/logs \
    sonarqube:community
fi

echo ""
echo "================================================================"
echo " Installation terminée"
echo "  Jenkins   : http://localhost:8080"
echo "  SonarQube : http://localhost:9000   (admin / admin au 1er login)"
echo "  Mot de passe initial Jenkins :"
for i in $(seq 1 30); do
  if [ -f /var/lib/jenkins/secrets/initialAdminPassword ]; then
    cat /var/lib/jenkins/secrets/initialAdminPassword; break
  fi
  sleep 5
done
echo "================================================================"
