from fastapi.testclient import TestClient
from app.main import app
from app.services.pipeline import parse_youtube_url

client = TestClient(app)


def test_health():
    resp = client.get("/health")
    assert resp.status_code == 200
    assert resp.json()["status"] == "ok"


def test_parse_youtube_urls():
    assert parse_youtube_url("https://www.youtube.com/watch?v=dQw4w9WgXcQ") == ("dQw4w9WgXcQ", False)
    assert parse_youtube_url("https://youtu.be/aqz-KE-bpKQ") == ("aqz-KE-bpKQ", False)
    assert parse_youtube_url("https://www.youtube.com/live/jfKfPfyJRdk") == ("jfKfPfyJRdk", True)
    assert parse_youtube_url("https://example.com/not-youtube") == (None, False)


def test_auth_and_project_isolation():
    r1 = client.post("/api/auth/register", json={"email": "alice@example.com", "password": "password123", "display_name": "Alice"})
    assert r1.status_code == 200
    token_a = r1.json()["access_token"]

    r2 = client.post("/api/auth/register", json={"email": "bob@example.com", "password": "password123", "display_name": "Bob"})
    assert r2.status_code == 200
    token_b = r2.json()["access_token"]

    created = client.post(
        "/api/projects",
        headers={"Authorization": f"Bearer {token_a}"},
        json={"title": "Alice Video", "source_url": "https://youtu.be/aqz-KE-bpKQ"},
    )
    assert created.status_code == 200
    pid = created.json()["id"]

    # Bob cannot read Alice's project
    forbidden = client.get(f"/api/projects/{pid}", headers={"Authorization": f"Bearer {token_b}"})
    assert forbidden.status_code == 404
