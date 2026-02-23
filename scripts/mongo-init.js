// Switch to the target database
db = db.getSiblingDB('trades');

// Create 'trades' collection with schema validation based on application.yml
db.createCollection("trades", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["tradeDate", "settleDate", "price", "quantity"],
      properties: {
        tradeDate: {
          bsonType: "string",
          pattern: "^\\d{8}$",
          description: "must be a string in yyyyMMdd format"
        },
        settleDate: {
          bsonType: "string",
          pattern: "^\\d{8}$",
          description: "must be a string in yyyyMMdd format"
        },
        price: {
          bsonType: ["double", "decimal", "int", "long"],
          minimum: 0,
          description: "must be a non-negative number"
        },
        quantity: {
          bsonType: ["double", "decimal", "int", "long"],
          minimum: 1,
          description: "must be a number greater than or equal to 1"
        }
      }
    }
  }
});

// Create 'trade_dedupe' collection
db.createCollection("trade_dedupe");

// Create TTL index for deduplication (PT48H = 48 hours = 172800 seconds)
// Note: Ensure your code inserts a date field named 'createdDate' (or similar) into this collection.
db.trade_dedupe.createIndex({ "createdDate": 1 }, { expireAfterSeconds: 172800 });

print("Database 'trades' initialized with collections and validation rules.");