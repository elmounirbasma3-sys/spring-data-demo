# RabbitMQ — Producer & Consumer avec Spring Boot

Deux toutes petites applications Spring Boot qui **ne se parlent jamais directement** :
l'une émet des **événements** (producer), l'autre les **consomme** (consumer),
et entre elles un **broker RabbitMQ** (installé via Docker) fait le tampon.

```
 POST /api/orders
        │
        ▼
┌──────────────────┐   convertAndSend()    ┌────────────┐  routingKey   ┌──────────────┐
│  PRODUCER        │ ────────────────────► │  EXCHANGE  │ « order.     │  QUEUE       │
│  (Spring Boot)   │      JSON             │  « direct »│   created »   │ « durable »  │
│  OrderController │                       │order.exch. │ ────────────► │ order.queue  │
└──────────────────┘                       └────────────┘               └──────┬───────┘
                                                                               │ @RabbitListener
                                                                               ▼
                                                                    ┌──────────────────┐
                                                                    │  CONSUMER        │
                                                                    │  (Spring Boot)   │
                                                                    │  OrderListener   │
                                                                    └──────────────────┘
```

---

## 1. Le concept : c'est quoi, RabbitMQ ?

### Le problème qu'il résout

Imaginez deux applications qui doivent collaborer : quand une commande est créée,
un autre service doit en être informé (envoyer un mail, mettre à jour un stock…).
Sans RabbitMQ, l'application A appellerait directement l'application B (API REST).
Problèmes : si B est en panne ou débordée, A échoue aussi ; A et B sont **couplées**
(elles doivent être disponibles en même temps) ; ajouter un 3ᵉ destinataire oblige
à modifier A.

Avec un **broker de messages** (RabbitMQ), A **publie un événement** et continue sa vie.
B le lit **quand elle peut**. Le broker stocke les messages en attendant.

### Les 4 acteurs à connaître

| Acteur | Rôle | Dans cette démo |
|---|---|---|
| **Producer** (producteur) | Publie des messages | `OrderProducer` → `rabbitTemplate.convertAndSend(...)` |
| **Exchange** | Reçoit les messages du producer et les **route** vers la/les bonne(s) queue(s) selon la *routing key*. Le producer ne connaît **jamais** la queue. | `order.exchange`, type `direct` |
| **Queue** (file) | Stocke les messages en attendant qu'on les consomme. Peut être **durable** (= survit aux redémarrages). | `order.queue`, durable |
| **Consumer** (consommateur) | Lit et traite les messages de la queue | `OrderListener` avec `@RabbitListener` |

Le **Binding** est le « branchement » qui relie un Exchange à une Queue avec une
routing key : quand un message arrive sur l'exchange avec cette routing key,
il est copié dans la queue correspondante.

### Les types d'Exchange (à retenir)

| Type | Routage | Usage typique |
|---|---|---|
| `direct` | routing key **exacte** | 1 type de message → 1 queue (**notre cas**) |
| `fanout` | à **toutes** les queues liées, routing key ignorée | diffusion du même message à tout le monde |
| `topic` | routing key par **motifs** (`order.*`, `order.created.eu`) | routage fin par catégories |
| `headers` | selon des en-têtes du message (rare) | cas particuliers |

### Pourquoi c'est puissant : découplage + asynchronie

- **Découplage** : producer et consumer ne se connaissent pas (ni URL, ni IP).
  On peut arrêter, remplacer ou dupliquer le consumer sans toucher au producer.
- **Asynchrone** : la réponse HTTP du producer revient immédiatement ;
  le traitement consumer (souvent lent : mail, appel API tierce…) se fait après.
- **Résilience** : consumer éteint pendant 1 h ? Les messages attendent dans la queue
  durable. Au redémarrage, il rattrape tout.
- **Équilibrage** : on peut lancer **plusieurs consumers** sur la même queue ;
  RabbitMQ distribue chaque message à **un seul** d'entre eux
  (*competing consumers* → montée en charge horizontale).

---

## 2. La démarche dans le code, étape par étape

### Étape 0 — Installer RabbitMQ

Pas d'installation locale : `docker-compose.yml` démarre
`rabbitmq:3-management-alpine` (le broker + son interface web sur le port **15672**,
identifiants `rabbitmq` / `rabbitmq`), avec un healthcheck et un volume persistant.
Les deux applications ne démarrent qu'une fois RabbitMQ prêt (`depends_on: service_healthy`).

### Étape 1 — La dépendance Spring commune : `spring-boot-starter-amqp`

C'est **la** réponse à « quelle dépendance Spring utiliser ? » — **la même dans les deux `pom.xml`** :

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
```

Elle apporte (transitivement) `spring-amqp` + `spring-rabbit` (le client RabbitMQ) et
Spring Boot auto-configure : la connexion (`ConnectionFactory`), le `RabbitTemplate`,
le `RabbitAdmin` (qui déclare l'infrastructure) et les conteneurs d'écoute.

> Pourquoi les **deux** apps doivent l'avoir ? Parce que parler à RabbitMQ
> (protocole **AMQP**), publier (`RabbitTemplate`), écouter (`@RabbitListener`)
> et déclarer Exchange/Queue/Binding sont des fonctions de cette bibliothèque.
> Sans elle, chaque application est aveugle et sourde vis-à-vis du broker.

Différences assumées : le producer ajoute `spring-boot-starter-web` (pour déclencher
l'envoi par HTTP), le consumer ajoute `jackson-databind` (pour la conversion JSON,
qu'il n'obtient pas via le web). En dehors de ça, **même Spring Boot 3.3.5 / Java 17**
que `spring-data-demo`.

### Étape 2 — Déclarer l'infrastructure (identique des deux côtés)

Dans `RabbitConfig.java` de chaque application, 3 beans :

1. `DirectExchange order.exchange` — durable
2. `Queue order.queue` — durable (`QueueBuilder.durable(...)`)
3. `Binding` reliant la queue à l'exchange avec la routing key `order.created`

Au démarrage, `RabbitAdmin` envoie ces déclarations au broker.
Elles sont **idempotentes** : la 2ᵉ application qui déclare la même chose ne casse rien.
⚠️ Mais si une déclaration diffère (ex : durable différent), RabbitMQ répond
`PRECONDITION_FAILED` et ferme le canal. **Les noms et arguments doivent matcher.**

### Étape 3 — Le « contrat » : l'événement JSON

L'événement métier est un simple `record OrderEvent` présent (en copie conforme)
dans les deux applications :

```java
public record OrderEvent(String orderId, String customerName, String product,
                         int quantity, double price, String status, String createdAt) {}
```

Ce qui voyage dans RabbitMQ, ce n'est pas l'objet Java mais du **JSON** :
la classe n'a d'importance que par les noms/types de ses champs.
Côté émission comme côté réception, un `Jackson2JsonMessageConverter` convertit.

### Étape 4 — Produire (producer)

```
POST /api/orders  {"customerName":"Sara","product":"Livre Spring Data","quantity":2,"price":19.99}
   → OrderController crée l'OrderEvent (UUID + timestamp)
   → OrderProducer : rabbitTemplate.convertAndSend("order.exchange", "order.created", event)
   → HTTP 201 Created (réponse immédiate, le consumer n'a pas encore traité)
```

Le `convertAndSend(...)` sérialise en JSON, publie sur l'exchange avec la routing key,
RabbitMQ trouve le binding `order.created` → copie le message dans `order.queue`, durablement.

### Étape 5 — Consommer (consumer)

`SimpleRabbitListenerContainerFactory` (créé par Spring) boucle en permanence :
attendre un message → le retirer de la queue → le désérialiser en `OrderEvent`
→ appeler la méthode annotée :

```java
@RabbitListener(queues = RabbitConstants.QUEUE_NAME)   // "order.queue"
public void handleOrderCreated(OrderEvent event) { /* votre logique métier */ }
```

Si la méthode se termine sans exception, le message est **acquitté (ACK)** et supprimé
définitivement. En cas d'exception, il est rejeté (NACK/requeue par défaut) — parfait
pour ne pas perdre de messages en cas de bug/passage à vide du consumer.

---

## 3. Lancer la démo

### Option A — Tout en Docker (recommandé pour découvrir)

```bash
cd rabbitmq-demo
docker compose up --build
```

Puis envoyez une commande (dans un *autre* terminal) :

```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Sara","product":"Livre Spring Data","quantity":2,"price":19.99}'
```

Regardez les logs du consumer (`docker compose logs -f consumer`) : il affiche la commande reçue.
Interface RabbitMQ : <http://localhost:15672> (login `rabbitmq` / `rabbitmq`)
→ onglet *Queues* : vous verrez `order.queue` et le compteur de messages.

Arrêter : `docker compose down` (les messages survivent grâce au volume)
ou `docker compose down -v` pour tout effacer.

### Option B — RabbitMQ en Docker, les apps en local (idéal pour déboguer)

```bash
docker compose up rabbitmq -d                      # broker seul

# terminal 1
cd consumer-app && mvn spring-boot:run

# terminal 2
cd producer-app && mvn spring-boot:run

# terminal 3 : le curl ci-dessus
```

L'ordre de démarrage n'a **aucune importance** : chaque application déclare
l'infrastructure au démarrage, et la queue durable garde les messages pour le consumer.

### 🧪 L'expérience à faire pour « sentir » l'asynchrone

1. Arrêtez le **consumer** (`docker compose stop consumer`).
2. Envoyez 3 commandes avec le producer.
3. Interface RabbitMQ → `order.queue` : **3 messages en attente** (*Ready*).
4. Redémarrez le consumer : il rattrape les 3 messages d'un coup.

C'est exactement ce qu'un appel REST direct ne permettrait pas.

---

## 4. Structure

```
rabbitmq-demo/
├── docker-compose.yml            RabbitMQ + producer + consumer
├── producer-app/
│   ├── Dockerfile                build multi-stage Maven → JRE alpine
│   ├── pom.xml                   spring-boot-starter-amqp + starter-web
│   └── src/main/java/com/example/producer/
│       ├── ProducerApplication.java
│       ├── config/RabbitConfig.java        Exchange, Queue, Binding, converter, RabbitTemplate
│       ├── config/RabbitConstants.java     noms partagés (exchange/queue/routingKey)
│       ├── controller/OrderController.java POST /api/orders (déclencheur HTTP)
│       ├── dto/CreateOrderRequest.java     corps de la requête entrante
│       ├── event/OrderEvent.java           contrat JSON partagé
│       └── producer/OrderProducer.java     convertAndSend(...)
└── consumer-app/
    ├── Dockerfile
    ├── pom.xml                   spring-boot-starter-amqp (+ jackson-databind)
    └── src/main/java/com/example/consumer/
        ├── ConsumerApplication.java
        ├── config/RabbitConfig.java        mêmes beans + fabrique de listeners
        ├── config/RabbitConstants.java     copie conforme (mêmes valeurs !)
        ├── event/OrderEvent.java           copie conforme (mêmes champs !)
        └── listener/OrderListener.java     @RabbitListener handleOrderCreated(...)
```

Chaque `Dockerfile` est en 2 étapes : Maven+JDK compile le `.jar`, puis une petite
image JRE Alpine l'exécute — l'image finale est légère et n'embarque pas Maven.

---

## 5. Pièges classiques (et leurs symptômes)

1. **Noms différents** (`order-exchange` d'un côté, `order.exchange` de l'autre)
   → le message n'est routé nulle part et **disparaît sans erreur** (le producer croit
   que tout va bien car la publication aboutit sur l'exchange).
2. **Arguments différents** (durable `true` vs `false`) → `PRECONDITION_FAILED`,
   RabbitMQ ferme le canal de l'application fautive au démarrage.
3. **Champs JSON différents** entre les deux `OrderEvent` → erreur de désérialisation
   côté consumer, message rejeté en boucle.
4. **Oublier le Binding** → l'exchange reçoit mais aucune queue n'est liée avec la
   routing key : message perdu. (Vérifiable dans l'interface : onglet *Exchanges* → *Bindings*.)
5. **`localhost` dans Docker** → dans un conteneur, `localhost` c'est le conteneur lui-même,
   pas RabbitMQ. D'où `RABBITMQ_HOST=rabbitmq` (nom du service) dans `docker-compose.yml`.
6. **Queue non durable / pas de volume** → les messages en attente sont perdus au redémarrage.

## 6. Pour aller plus loin

- **Plusieurs types d'événements** : une queue + une routing key par type
  (`order.created`, `order.cancelled`…), ou un exchange `topic` avec `order.*`.
- **Plusieurs consumers en parallèle** : `docker compose up --scale consumer=3` —
  chaque message n'est traité que par **un** des consumers (competing consumers).
- **Dead Letter Exchange (DLX)** : les messages impossibles à traiter (après N échecs)
  sont envoyés dans une queue « poubelle » à inspecter, au lieu de boucler indéfiniment.
- **Module partagé** : extraire `OrderEvent` + `RabbitConstants` dans une lib Maven
  commune aux deux applications pour garantir le contrat par compilation.
- **Confirmer la publication** (*publisher confirms*) : être alerté si le broker
  n'a pas reçu le message.
