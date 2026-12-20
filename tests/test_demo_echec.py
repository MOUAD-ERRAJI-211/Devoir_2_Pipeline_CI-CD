# Test volontairement faux : demontre que le pipeline s'arrete si le build echoue
def test_demo_echec_volontaire(client):
    assert client.get("/").json()["message"] == "message volontairement faux"
