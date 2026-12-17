package com.VirSans.VSstudio;

public class PlayerControllerComponent extends Component {

    private float moveSpeed = 6.0f;
    private float jumpForce = 5.5f;
    private boolean isGrounded = false;

    @Override
    public String getComponentName() {
        return "Player Controller";
    }

    @Override
    public void start() {
        if (gameObject != null && gameObject.getRigidBody3D() != null) {
            gameObject.getRigidBody3D().restitution = 0.0f;
            gameObject.getRigidBody3D().friction = 0.8f;
        }
    }

    @Override
    public void update(float deltaTime) {
        if (gameObject == null || gameObject.getRigidBody3D() == null) return;

        RigidBody3D body = gameObject.getRigidBody3D();
        
        // Lock upright orientation using direct quaternion fields
        body.orientation.w = 1.0f;
        body.orientation.x = 0.0f;
        body.orientation.y = 0.0f;
        body.orientation.z = 0.0f;

        body.angularVelocity.set(0, 0, 0);

        if (body.position.y <= 0.6f || Math.abs(body.linearVelocity.y) < 0.05f) {
            isGrounded = true;
        }
    }

    public boolean isGrounded() { return isGrounded; }
}