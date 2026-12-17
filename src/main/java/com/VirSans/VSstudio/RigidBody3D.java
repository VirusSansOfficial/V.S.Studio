package com.VirSans.VSstudio;

public class RigidBody3D {

    public enum BodyType { DYNAMIC, STATIC, DISABLED }

    public BodyType bodyType = BodyType.DYNAMIC;

    // Linear & Angular Motion Vectors
    public Vector3 position = new Vector3();
    public Vector3 linearVelocity = new Vector3();
    
    public Quaternion orientation = new Quaternion();
    public Vector3 angularVelocity = new Vector3();

    // Mass & Inertia Properties
    public float mass = 1.0f;
    public float invMass = 1.0f;

    // Diagonal Local Inertia Tensor & Inverse Inertia
    public Vector3 inertiaLocal = new Vector3(1, 1, 1);
    public Vector3 invInertiaLocal = new Vector3(1, 1, 1);

    // Material Properties
    public float restitution = 0.2f; // Bounciness
    public float friction = 0.4f;    // Friction coefficient

    public RigidBody3D() {
        updateMassProperties(1.0f, new Vector3(1, 1, 1));
    }

    public void updateMassProperties(float mass, Vector3 size) {
        this.mass = mass;
        if (bodyType == BodyType.STATIC || mass <= 0.0f) {
            this.invMass = 0.0f;
            this.inertiaLocal.set(0, 0, 0);
            this.invInertiaLocal.set(0, 0, 0);
        } else {
            this.invMass = 1.0f / mass;
            float ix = (1.0f / 12.0f) * mass * (size.y * size.y + size.z * size.z);
            float iy = (1.0f / 12.0f) * mass * (size.x * size.x + size.z * size.z);
            float iz = (1.0f / 12.0f) * mass * (size.x * size.x + size.y * size.y);

            this.inertiaLocal.set(ix, iy, iz);
            this.invInertiaLocal.set(1.0f / ix, 1.0f / iy, 1.0f / iz);
        }
    }

    public Vector3 applyInvInertiaWorld(Vector3 worldTorque) {
        if (bodyType != BodyType.DYNAMIC) return new Vector3(0, 0, 0);
        // 1. Transform World Torque to Local Space
        Quaternion invOrient = orientation.conjugate();
        Vector3 localTorque = invOrient.rotateVector(worldTorque);

        // 2. Multiply by Local Inverse Inertia Tensor
        Vector3 localDeltaOmega = new Vector3(
            localTorque.x * invInertiaLocal.x,
            localTorque.y * invInertiaLocal.y,
            localTorque.z * invInertiaLocal.z
        );

        // 3. Transform Local Angular Acceleration back to World Space
        return orientation.rotateVector(localDeltaOmega);
    }

    public void applyLinearImpulse(Vector3 impulse) {
        if (bodyType != BodyType.DYNAMIC) return;
        linearVelocity = linearVelocity.add(impulse.scale(invMass));
    }

    public void applyAngularImpulse(Vector3 torqueImpulse) {
        if (bodyType != BodyType.DYNAMIC) return;
        Vector3 worldDeltaAngular = applyInvInertiaWorld(torqueImpulse);
        angularVelocity = angularVelocity.add(worldDeltaAngular);
    }

    public void applyImpulseAtPoint(Vector3 impulse, Vector3 contactPoint) {
        if (bodyType != BodyType.DYNAMIC) return;
        applyLinearImpulse(impulse);
        Vector3 r = contactPoint.sub(position);
        Vector3 torqueImpulse = r.cross(impulse);
        applyAngularImpulse(torqueImpulse);
    }


    // 2. Parameterized (3-arg) Constructor
    public RigidBody3D(BodyType bodyType, float mass, Vector3 halfExtents) {
        this.bodyType = bodyType;
        this.mass = mass;
        this.invMass = (bodyType == BodyType.STATIC || mass <= 0.0f) ? 0.0f : 1.0f / mass;
        updateMassProperties(mass, halfExtents);
    }
}