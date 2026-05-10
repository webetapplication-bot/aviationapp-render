# Deploiement du serveur AviationApp sur Render

Objectif : obtenir une URL publique HTTPS pour le mode Live Android.

## Ce qui a ete prepare

- `AviationHttpServer` lit maintenant le port depuis la variable `PORT`.
- Le serveur ecoute sur `0.0.0.0`, necessaire pour un service web public.
- L'endpoint `/health` permet a Render de verifier que le serveur tourne.
- `pom.xml` genere un jar executable : `target/aviationapp-server.jar`.
- `Dockerfile` construit et lance ce jar.
- `render.yaml` declare un service web Docker.

## Test local

Depuis la racine du projet :

```powershell
mvn -q -DskipTests package
java -jar target\aviationapp-server.jar
```

Puis ouvrir :

```text
http://localhost:8080/health
```

## Deploiement Render

1. Creer ou ouvrir un compte Render.
2. Mettre ce projet sur GitHub.
3. Dans Render, choisir `New` puis `Blueprint`.
4. Connecter le depot GitHub du projet.
5. Render detectera `render.yaml`.
6. Lancer le deploiement.
7. Quand le deploiement est termine, tester :

```text
https://TON-SERVICE.onrender.com/health
```

Puis tester :

```text
https://TON-SERVICE.onrender.com/api/aircraft/visible?lat=46.34&lon=-72.54&heading=90&radiusKm=300&viewAngleDeg=360&maxResults=3&details=false
```

## Brancher Unity sur le serveur en ligne

Dans Unity :

1. Ouvrir `SampleScene`.
2. Selectionner l'objet qui contient `AircraftApiClient`.
3. Remplacer `Android Service Url Override` par :

```text
https://TON-SERVICE.onrender.com/api/aircraft/visible
```

4. Refaire `Build And Run`.
5. Dans l'app, appuyer sur `Live`.

Le mode `Demo` reste disponible si le service Render est en demarrage ou si les APIs aviation ne repondent pas.
