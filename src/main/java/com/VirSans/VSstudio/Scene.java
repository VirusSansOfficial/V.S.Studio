package com.VirSans.VSstudio;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Scene {

    private final List<GameObject> gameObjects = new ArrayList<>();
    private final PhysicsEngine physicsEngine = new PhysicsEngine();
    private boolean isPlaying = false;

    // Single-instance Player tracking
    private GameObject playerObject = null;

    public Scene() {}

    public synchronized boolean hasPlayer() {
        return playerObject != null;
    }

    public synchronized GameObject getPlayerObject() {
        return playerObject;
    }

    // Single-instance Player Template Spawner
    public synchronized GameObject spawnPlayerTemplate() {
        if (hasPlayer()) {
            // Player already exists in scene! Block duplicate placement.
            return null;
        }

        GameObject player = new GameObject("PlayerCharacter", GameObject.ObjectType.CUBE);
        player.setTag("PLAYER");
        player.getTransform().posY = 2.0f;

        // Attach default RigidBody3D for character physics
        RigidBody3D playerBody = new RigidBody3D(RigidBody3D.BodyType.DYNAMIC, 1.0f, new Vector3(1, 1, 1));
        playerBody.restitution = 0.0f;
        playerBody.friction = 0.8f;
        player.setRigidBody3D(playerBody);

        // Attach default PlayerControllerComponent script
        PlayerControllerComponent controllerScript = new PlayerControllerComponent();
        player.addComponent(controllerScript);

        gameObjects.add(player);
        playerObject = player;
        return player;
    }

    public synchronized void setPlaying(boolean playing) {
        this.isPlaying = playing;
        if (playing) {
            // Sync RigidBody3D states from current Transform positions before play starts
            for (GameObject obj : gameObjects) {
                if (obj.getRigidBody3D() != null) {
                    physicsEngine.syncRigidBodyFromTransform(obj.getRigidBody3D(), obj.getTransform());
                }
            }
        }
    }

    public synchronized boolean isPlaying() {
        return isPlaying;
    }

    public synchronized void update(float deltaTime) {
        if (isPlaying) {
            // Update custom components & scripts attached to game objects
            for (int i = 0; i < gameObjects.size(); i++) {
                gameObjects.get(i).updateComponents(deltaTime);
            }

            // Step 3D Physics Engine
            physicsEngine.step(gameObjects, deltaTime);
        }
    }

    public synchronized void addObject(GameObject obj) {
        if ("PLAYER".equalsIgnoreCase(obj.getTag())) {
            if (hasPlayer()) return; // Block duplicate player manually added
            playerObject = obj;
        }
        gameObjects.add(obj);
    }

    public synchronized void removeObject(GameObject obj) {
        if (obj == playerObject) {
            playerObject = null; // Free up player slot for future placement
        }
        gameObjects.remove(obj);
    }

    public synchronized List<GameObject> getGameObjects() {
        return new ArrayList<>(gameObjects);
    }

    public synchronized String toJsonString() {
        try {
            JSONObject root = new JSONObject();
            JSONArray array = new JSONArray();

            for (GameObject obj : gameObjects) {
                JSONObject objJson = new JSONObject();
                objJson.put("name", obj.getName());
                objJson.put("type", obj.getType().name());
                objJson.put("tag", obj.getTag());

                if (obj.getRigidBody3D() != null) {
                    objJson.put("bodyType", obj.getRigidBody3D().bodyType.name());
                }

                Transform t = obj.getTransform();
                JSONObject tJson = new JSONObject();
                tJson.put("posX", (double) t.posX);
                tJson.put("posY", (double) t.posY);
                tJson.put("posZ", (double) t.posZ);
                tJson.put("rotX", (double) t.rotX);
                tJson.put("rotY", (double) t.rotY);
                tJson.put("rotZ", (double) t.rotZ);
                tJson.put("scaleX", (double) t.scaleX);
                tJson.put("scaleY", (double) t.scaleY);
                tJson.put("scaleZ", (double) t.scaleZ);
                objJson.put("transform", tJson);

                array.put(objJson);
            }

            root.put("objects", array);
            return root.toString(4);

        } catch (Exception e) {
            e.printStackTrace();
            return "{}";
        }
    }

    public synchronized void loadFromJsonString(String jsonStr) {
        try {
            gameObjects.clear();
            playerObject = null; // Reset player reference on scene load

            JSONObject root = new JSONObject(jsonStr);
            if (!root.has("objects")) return;

            JSONArray array = root.getJSONArray("objects");
            for (int i = 0; i < array.length(); i++) {
                JSONObject objJson = array.getJSONObject(i);
                String name = objJson.optString("name", "Object");
                String typeStr = objJson.optString("type", "CUBE");
                String tagStr = objJson.optString("tag", "Untagged");

                GameObject.ObjectType type = GameObject.ObjectType.CUBE;
                try {
                    type = GameObject.ObjectType.valueOf(typeStr);
                } catch (Exception ignored) {}

                GameObject obj = new GameObject(name, type);
                obj.setTag(tagStr);

                if (objJson.has("bodyType") && obj.getRigidBody3D() != null) {
                    try {
                        obj.getRigidBody3D().bodyType = RigidBody3D.BodyType.valueOf(objJson.getString("bodyType"));
                    } catch (Exception ignored) {}
                }

                if (objJson.has("transform")) {
                    JSONObject tJson = objJson.getJSONObject("transform");
                    Transform t = obj.getTransform();
                    t.posX = (float) tJson.optDouble("posX", 0.0);
                    t.posY = (float) tJson.optDouble("posY", 0.0);
                    t.posZ = (float) tJson.optDouble("posZ", 0.0);
                    t.rotX = (float) tJson.optDouble("rotX", 0.0);
                    t.rotY = (float) tJson.optDouble("rotY", 0.0);
                    t.rotZ = (float) tJson.optDouble("rotZ", 0.0);
                    t.scaleX = (float) tJson.optDouble("scaleX", 1.0);
                    t.scaleY = (float) tJson.optDouble("scaleY", 1.0);
                    t.scaleZ = (float) tJson.optDouble("scaleZ", 1.0);

                    if (obj.getRigidBody3D() != null) {
                        physicsEngine.syncRigidBodyFromTransform(obj.getRigidBody3D(), t);
                    }
                }

                // Restore single player reference if tagged as PLAYER
                if ("PLAYER".equalsIgnoreCase(tagStr)) {
                    playerObject = obj;
                }

                gameObjects.add(obj);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
              }
