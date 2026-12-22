# spring-data-demo

Projet Maven simple pour comprendre **Spring Data JPA** et les **Query Methods**.
Base H2 en mémoire : rien à installer à part Java 17+ et Maven.

## Lancer

```bash
cd spring-data-demo
mvn spring-boot:run     # exécute la démo (18 requêtes commentées) et affiche le SQL généré
mvn test                # exécute les tests @DataJpaTest
```

## Structure

```
src/main/java/com/example/springdata
├── SpringDataDemoApplication.java
├── DemoRunner.java                  -> lance la démo au démarrage
├── entity/    Author, Book, Category (1-N et N-N)
├── repository/
│   ├── BookRepository.java          -> TOUTES les query methods, commentées  ⭐
│   ├── AuthorRepository.java
│   └── BookSummary, AuthorStats     -> projections
└── service/QueryDemoService.java    -> données de test + appel de chaque méthode
```

## Anatomie d'une query method

```
findDistinctByAvailableTrueAndPagesGreaterThanEqualAndPriceLessThan...OrderByPublishedDateDescTitleAsc
└sujet┘└mod.┘└By┘└────────────── critères (And / Or) ──────────────┘└──────────── tri ────────────┘
```

| Partie | Exemples |
|---|---|
| Sujet | `find`, `read`, `get`, `query`, `count`, `exists`, `delete` |
| Modificateurs | `Distinct`, `Top3`, `First` |
| Mots-clés | `Is`, `Not`, `Between`, `LessThan`, `GreaterThanEqual`, `After`, `Before`, `Like`, `Containing`, `StartingWith`, `EndingWith`, `In`, `NotIn`, `True`, `False`, `IsNull`, `IgnoreCase` |
| Relations | `AuthorLastName` ou `Author_LastName` (jointure automatique) |
| Tri | `OrderByPriceDesc`, ou paramètre `Sort` / `Pageable` |
| Retour | `List`, `Optional`, `Page`, `Slice`, `Stream`, `long`, `boolean`, projections |

## Quand utiliser quoi ?

| Besoin | Solution |
|---|---|
| 1 à 3 critères simples | Query method dérivée |
| Nom de méthode illisible, parenthèses `(A or B) and C` | `@Query` (JPQL) |
| `GROUP BY` / `HAVING` / agrégats | `@Query` + projection |
| Éviter le problème N+1 | `join fetch` dans `@Query` |
| Filtres optionnels dynamiques | `@Query` avec `:param is null or ...`, ou `Specification` |
| Fonction spécifique à la base | `@Query(nativeQuery = true)` |
| UPDATE / DELETE en masse | `@Modifying @Query` |
| Ne lire que quelques colonnes | Projection interface / DTO |

## Pièges à connaître

1. `And` / `Or` ne peuvent pas être parenthésés dans un nom de méthode.
2. Une relation `LAZY` doit être lue dans une transaction (`@Transactional`), sinon `LazyInitializationException`.
3. Les `@Modifying` et `deleteBy...` nécessitent une transaction.
4. `deleteBy...` dérivé charge les entités une à une, alors que `@Modifying @Query("delete ...")` fait un seul `DELETE`.
5. Une faute dans le nom d'une propriété fait échouer le **démarrage** de l'application (pratique : l'erreur est détectée tôt).
6. Activez `spring.jpa.show-sql=true` pour voir le SQL réellement généré.

---

## Suite : RabbitMQ (producer / consumer)

Le dossier [`rabbitmq-demo/`](rabbitmq-demo/) montre la communication **asynchrone
par messages** entre deux applications Spring Boot **totalement découplées** :

- **RabbitMQ en Docker** (`rabbitmq-demo/docker-compose.yml`) — rien à installer localement.
- **Producer** (`producer-app/`) : reçoit `POST /api/orders` et publie un événement JSON.
- **Consumer** (`consumer-app/`) : reçoit les événements via `@RabbitListener` et les traite.
- **Dépendance commune aux deux applications : `spring-boot-starter-amqp`** (Spring AMQP).

```bash
cd rabbitmq-demo && docker compose up --build
# puis : curl -X POST http://localhost:8081/api/orders -H "Content-Type: application/json" \
#   -d '{"customerName":"Sara","product":"Livre Spring Data","quantity":2,"price":19.99}'
```

👉 Explication complète du concept (exchange, queue, binding, routing key, ACK…)
et mode d'emploi dans [`rabbitmq-demo/README.md`](rabbitmq-demo/README.md).
