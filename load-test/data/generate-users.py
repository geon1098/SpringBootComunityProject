import json

users = []
for i in range(1, 51):
    users.append({
        "email": f"testuser{i}@test.com",
        "password": "test1234!!",
        "nickname": f"testuser{i}"
    })

with open("users.json", "w", encoding="utf-8") as f:
    json.dump(users, f, indent=2, ensure_ascii=False)

print(f"Generated {len(users)} users → users.json")
