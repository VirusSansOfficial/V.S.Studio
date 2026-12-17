package com.VirSans.VSstudio;

public abstract class Component {
    protected GameObject gameObject;
    protected boolean enabled = true;

    public void setGameObject(GameObject gameObject) {
        this.gameObject = gameObject;
    }

    public GameObject getGameObject() {
        return gameObject;
    }

    public abstract String getComponentName();

    public void start() {}
    public void update(float deltaTime) {}
    public void onDestroy() {}
}