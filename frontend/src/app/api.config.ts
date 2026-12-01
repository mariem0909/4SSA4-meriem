/**
 * URL de base de l'API backend.
 *
 * On utilise un chemin RELATIF "/api" au lieu de "http://localhost:8080" :
 *  - en développement (ng serve) : proxy.conf.json redirige /api -> http://localhost:8080
 *  - en Docker / Kubernetes      : nginx (frontend/nginx.conf) redirige /api -> http://backend:8080
 * Ainsi la même image Docker fonctionne sur n'importe quelle machine (VM, Minikube...).
 */
export const API_URL = '/api';
