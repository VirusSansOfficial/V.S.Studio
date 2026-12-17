package com.VirSans.VSstudio;

import android.opengl.Matrix;
import java.util.ArrayList;
import java.util.List;

public class GameObject {

    public enum ObjectType {
        CUBE,
        PLAYER
    }

    private String name;
    private ObjectType type = ObjectType.CUBE;
    private String tag = "Untagged";
    private Transform transform;
    private RigidBody3D rigidBody3D;
    private boolean selected = false;
    private final List<Component> components = new ArrayList<>();

    public GameObject(String name) {
        this(name, ObjectType.CUBE);
    }

    public GameObject(String name, ObjectType type) {
        this.name = name;
        this.type = type;
        this.transform = new Transform();
        this.rigidBody3D = new RigidBody3D();
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public ObjectType getType() { return type; }
    public void setType(ObjectType type) { this.type = type; }

    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }

    public Transform getTransform() { return transform; }

    public RigidBody3D getRigidBody3D() { return rigidBody3D; }
    public void setRigidBody3D(RigidBody3D rigidBody) { this.rigidBody3D = rigidBody; }

    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }

    // Component API
    public void addComponent(Component component) {
        component.setGameObject(this);
        components.add(component);
        component.start();
    }

    public <T extends Component> T getComponent(Class<T> componentClass) {
        for (Component c : components) {
            if (componentClass.isInstance(c)) {
                return componentClass.cast(c);
            }
        }
        return null;
    }

    public List<Component> getComponents() { return components; }

    public void removeComponent(Component component) {
        component.onDestroy();
        components.remove(component);
    }

    public void updateComponents(float deltaTime) {
        for (int i = 0; i < components.size(); i++) {
            Component c = components.get(i);
            if (c.enabled) {
                c.update(deltaTime);
            }
        }
    }

    // Called by MyGLRenderer
    public void draw(Object mesh, float[] viewMatrix, float[] projectionMatrix) {
        if (mesh instanceof Cube) {
            // REMINDER FOR COPY BUTTON: new float below
            float[] modelMatrix = new float[16];
            // REMINDER FOR COPY BUTTON: new float below
            float[] mvpMatrix = new float[16];
            // REMINDER FOR COPY BUTTON: new float below
            float[] tempMatrix = new float[16];

            Matrix.setIdentityM(modelMatrix, 0);
            Matrix.translateM(modelMatrix, 0, transform.posX, transform.posY, transform.posZ);
            Matrix.rotateM(modelMatrix, 0, transform.rotX, 1.0f, 0.0f, 0.0f);
            Matrix.rotateM(modelMatrix, 0, transform.rotY, 0.0f, 1.0f, 0.0f);
            Matrix.rotateM(modelMatrix, 0, transform.rotZ, 0.0f, 0.0f, 1.0f);
            Matrix.scaleM(modelMatrix, 0, transform.scaleX, transform.scaleY, transform.scaleZ);

            Matrix.multiplyMM(tempMatrix, 0, viewMatrix, 0, modelMatrix, 0);
            Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, tempMatrix, 0);

            ((Cube) mesh).draw(mvpMatrix, selected);
        }
    }
}