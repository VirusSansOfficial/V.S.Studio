package com.VirSans.VSstudio;

import java.util.List;

public class PhysicsEngine {

    private static final Vector3 GRAVITY = new Vector3(0.0f, -9.81f, 0.0f);
    private static final float LINEAR_DAMPING = 0.98f;
    private static final float ANGULAR_DAMPING = 0.95f;
    private static final float MAX_ANGULAR_VELOCITY = 8.0f;
    private static final int SOLVER_ITERATIONS = 4;

    public void step(List<GameObject> objects, float deltaTime) {
        if (deltaTime <= 0.0f) return;
        if (deltaTime > 0.05f) deltaTime = 0.05f;

        // 1. Integration Phase (Gravity, Linear Velocity, Angular Velocity)
        for (GameObject obj : objects) {
            RigidBody3D body = obj.getRigidBody3D();
            if (body == null || body.bodyType != RigidBody3D.BodyType.DYNAMIC) continue;

            body.linearVelocity = body.linearVelocity.add(GRAVITY.scale(deltaTime));
            body.position = body.position.add(body.linearVelocity.scale(deltaTime));

            // Clamp Angular Velocity
            float angSpeed = body.angularVelocity.length();
            if (angSpeed > MAX_ANGULAR_VELOCITY) {
                body.angularVelocity = body.angularVelocity.scale(MAX_ANGULAR_VELOCITY / angSpeed);
            }

            float ax = body.angularVelocity.x;
            float ay = body.angularVelocity.y;
            float az = body.angularVelocity.z;
            Quaternion spin = new Quaternion(0, ax, ay, az).multiply(body.orientation);

            body.orientation.w += spin.w * 0.5f * deltaTime;
            body.orientation.x += spin.x * 0.5f * deltaTime;
            body.orientation.y += spin.y * 0.5f * deltaTime;
            body.orientation.z += spin.z * 0.5f * deltaTime;
            body.orientation.normalize();

            body.linearVelocity = body.linearVelocity.scale((float) Math.pow(LINEAR_DAMPING, deltaTime * 60.0f));
            body.angularVelocity = body.angularVelocity.scale((float) Math.pow(ANGULAR_DAMPING, deltaTime * 60.0f));

            syncTransformFromRigidBody(obj.getTransform(), body);
        }

        // 2. Constraint & Collision Solver Passes
        for (int iter = 0; iter < SOLVER_ITERATIONS; iter++) {
            // Ground Plane Collisions (Y = 0)
            for (GameObject obj : objects) {
                RigidBody3D body = obj.getRigidBody3D();
                if (body == null || body.bodyType == RigidBody3D.BodyType.STATIC || body.bodyType == RigidBody3D.BodyType.DISABLED) continue;
                resolveGroundCollision(obj, body);
            }

            // Object-to-Object Collisions
            for (int i = 0; i < objects.size(); i++) {
                for (int j = i + 1; j < objects.size(); j++) {
                    GameObject aObj = objects.get(i);
                    GameObject bObj = objects.get(j);

                    RigidBody3D aBody = aObj.getRigidBody3D();
                    RigidBody3D bBody = bObj.getRigidBody3D();

                    if (aBody == null || bBody == null) continue;
                    if (aBody.bodyType == RigidBody3D.BodyType.DISABLED || bBody.bodyType == RigidBody3D.BodyType.DISABLED) continue;
                    if (aBody.bodyType == RigidBody3D.BodyType.STATIC && bBody.bodyType == RigidBody3D.BodyType.STATIC) continue;

                    // Static Platform vs Dynamic Body
                    if (aBody.bodyType == RigidBody3D.BodyType.STATIC && bBody.bodyType == RigidBody3D.BodyType.DYNAMIC) {
                        resolveStaticBoxCollision(bObj, bBody, aObj, aBody);
                    } else if (bBody.bodyType == RigidBody3D.BodyType.STATIC && aBody.bodyType == RigidBody3D.BodyType.DYNAMIC) {
                        resolveStaticBoxCollision(aObj, aBody, bObj, bBody);
                    } else {
                        // Dynamic vs Dynamic Box Solver
                        resolveSATBoxCollision(aObj, aBody, bObj, bBody);
                    }
                }
            }
        }
    }

    private void resolveGroundCollision(GameObject obj, RigidBody3D body) {
        Transform t = obj.getTransform();
        Vector3 halfSize = new Vector3(t.scaleX * 0.5f, t.scaleY * 0.5f, t.scaleZ * 0.5f);

        Vector3[] localCorners = new Vector3[] {
            new Vector3(-halfSize.x, -halfSize.y, -halfSize.z),
            new Vector3( halfSize.x, -halfSize.y, -halfSize.z),
            new Vector3(-halfSize.x,  halfSize.y, -halfSize.z),
            new Vector3( halfSize.x,  halfSize.y, -halfSize.z),
            new Vector3(-halfSize.x, -halfSize.y,  halfSize.z),
            new Vector3( halfSize.x, -halfSize.y,  halfSize.z),
            new Vector3(-halfSize.x,  halfSize.y,  halfSize.z),
            new Vector3( halfSize.x,  halfSize.y,  halfSize.z)
        };

        Vector3 groundNormal = new Vector3(0.0f, 1.0f, 0.0f);
        Vector3 contactSum = new Vector3(0.0f, 0.0f, 0.0f);
        int contactCount = 0;
        float maxPenetration = 0.0f;

        for (Vector3 lc : localCorners) {
            Vector3 worldCorner = body.orientation.rotateVector(lc).add(body.position);
            if (worldCorner.y < 0.0f) {
                contactCount++;
                float penetration = -worldCorner.y;
                if (penetration > maxPenetration) maxPenetration = penetration;
                contactSum = contactSum.add(worldCorner);
            }
        }

        if (contactCount > 0) {
            Vector3 contactPoint = contactSum.scale(1.0f / contactCount);

            if (maxPenetration > 0.001f) {
                body.position.y += maxPenetration * 0.85f;
                syncTransformFromRigidBody(t, body);
            }

            Vector3 r = contactPoint.sub(body.position);
            Vector3 vContact = body.linearVelocity.add(body.angularVelocity.cross(r));
            float vNormal = vContact.dot(groundNormal);

            if (vNormal < 0.0f) {
                float e = (Math.abs(vNormal) > 1.0f) ? body.restitution : 0.0f;

                Vector3 rCrossN = r.cross(groundNormal);
                Vector3 invI_rCrossN = body.applyInvInertiaWorld(rCrossN);
                float angularFactor = invI_rCrossN.cross(r).dot(groundNormal);

                float j = -(1.0f + e) * vNormal / (body.invMass + angularFactor);
                body.applyImpulseAtPoint(groundNormal.scale(j), contactPoint);

                Vector3 vTangent = vContact.sub(groundNormal.scale(vNormal));
                float tangentSpeed = vTangent.length();
                if (tangentSpeed > 0.01f) {
                    Vector3 tangentDir = vTangent.normalize();
                    float jFriction = -vContact.dot(tangentDir) / (body.invMass + angularFactor);
                    jFriction = Math.max(-j * body.friction, Math.min(j * body.friction, jFriction));
                    body.applyImpulseAtPoint(tangentDir.scale(jFriction), contactPoint);
                }
            }
        }
    }

    private void resolveStaticBoxCollision(GameObject dynObj, RigidBody3D dyn, GameObject statObj, RigidBody3D stat) {
        Transform tDyn = dynObj.getTransform();
        Transform tStat = statObj.getTransform();

        Vector3 halfDyn = new Vector3(tDyn.scaleX * 0.5f, tDyn.scaleY * 0.5f, tDyn.scaleZ * 0.5f);
        Vector3 halfStat = new Vector3(tStat.scaleX * 0.5f, tStat.scaleY * 0.5f, tStat.scaleZ * 0.5f);

        Quaternion invStatOrient = stat.orientation.conjugate();

        // 1. Center-to-center vector in Static Body's Local Space
        Vector3 deltaWorld = dyn.position.sub(stat.position);
        Vector3 deltaLocal = invStatOrient.rotateVector(deltaWorld);

        // Dynamic box axes rotated into Static body's local space
        Vector3 axDyn0 = invStatOrient.rotateVector(dyn.orientation.rotateVector(new Vector3(1, 0, 0)));
        Vector3 axDyn1 = invStatOrient.rotateVector(dyn.orientation.rotateVector(new Vector3(0, 1, 0)));
        Vector3 axDyn2 = invStatOrient.rotateVector(dyn.orientation.rotateVector(new Vector3(0, 0, 1)));

        // Project Dynamic Box extents onto Static Box local X, Y, Z
        float projX = halfDyn.x * Math.abs(axDyn0.x) + halfDyn.y * Math.abs(axDyn1.x) + halfDyn.z * Math.abs(axDyn2.x);
        float projY = halfDyn.x * Math.abs(axDyn0.y) + halfDyn.y * Math.abs(axDyn1.y) + halfDyn.z * Math.abs(axDyn2.y);
        float projZ = halfDyn.x * Math.abs(axDyn0.z) + halfDyn.y * Math.abs(axDyn1.z) + halfDyn.z * Math.abs(axDyn2.z);

        float overlapX = (projX + halfStat.x) - Math.abs(deltaLocal.x);
        float overlapY = (projY + halfStat.y) - Math.abs(deltaLocal.y);
        float overlapZ = (projZ + halfStat.z) - Math.abs(deltaLocal.z);

        // Separating axis found -> Immediate disengagement when fully past the platform bounds!
        if (overlapX <= 0.0001f || overlapY <= 0.0001f || overlapZ <= 0.0001f) {
            return;
        }

        // Find primary face of penetration in Static Body's local space
        Vector3 localNormal = new Vector3();
        float minOverlap = overlapX;
        localNormal.set(deltaLocal.x >= 0 ? 1.0f : -1.0f, 0.0f, 0.0f);

        if (overlapY < minOverlap) {
            minOverlap = overlapY;
            localNormal.set(0.0f, deltaLocal.y >= 0 ? 1.0f : -1.0f, 0.0f);
        }
        if (overlapZ < minOverlap) {
            minOverlap = overlapZ;
            localNormal.set(0.0f, 0.0f, deltaLocal.z >= 0 ? 1.0f : -1.0f);
        }

        Vector3 worldNormal = stat.orientation.rotateVector(localNormal).normalize();

        // Detect if center of mass is past the top platform edge
        boolean isTopFace = localNormal.y > 0.5f;
        boolean isOverEdge = isTopFace && (Math.abs(deltaLocal.x) > halfStat.x || Math.abs(deltaLocal.z) > halfStat.z);

        // Positional Separation: If center of mass is past the edge, reduce vertical lift so gravity can pull it down to roll off
        float sepFactor = isOverEdge ? 0.2f : 0.85f;
        dyn.position = dyn.position.add(worldNormal.scale(minOverlap * sepFactor));
        syncTransformFromRigidBody(tDyn, dyn);

        // 2. Compute Manifold Contact Point
        Vector3[] localCornersDyn = new Vector3[] {
            new Vector3(-halfDyn.x, -halfDyn.y, -halfDyn.z),
            new Vector3( halfDyn.x, -halfDyn.y, -halfDyn.z),
            new Vector3(-halfDyn.x,  halfDyn.y, -halfDyn.z),
            new Vector3( halfDyn.x,  halfDyn.y, -halfDyn.z),
            new Vector3(-halfDyn.x, -halfDyn.y,  halfDyn.z),
            new Vector3( halfDyn.x, -halfDyn.y,  halfDyn.z),
            new Vector3(-halfDyn.x,  halfDyn.y,  halfDyn.z),
            new Vector3( halfDyn.x,  halfDyn.y,  halfDyn.z)
        };

        Vector3 contactSum = new Vector3(0, 0, 0);
        int contactCount = 0;

        for (Vector3 lc : localCornersDyn) {
            Vector3 worldCorner = dyn.orientation.rotateVector(lc).add(dyn.position);
            Vector3 cornerInStatLocal = invStatOrient.rotateVector(worldCorner.sub(stat.position));

            if (Math.abs(cornerInStatLocal.x) <= halfStat.x + 0.1f &&
                Math.abs(cornerInStatLocal.y) <= halfStat.y + 0.1f &&
                Math.abs(cornerInStatLocal.z) <= halfStat.z + 0.1f) {
                contactSum = contactSum.add(worldCorner);
                contactCount++;
            }
        }

        Vector3 contactPoint;
        if (contactCount > 0) {
            contactPoint = contactSum.scale(1.0f / contactCount);
        } else {
            // Clamp contact point to nearest static edge so gravity creates a tipping pivot
            Vector3 clampedLocal = new Vector3(
                Math.max(-halfStat.x, Math.min(halfStat.x, deltaLocal.x)),
                halfStat.y,
                Math.max(-halfStat.z, Math.min(halfStat.z, deltaLocal.z))
            );
            contactPoint = stat.orientation.rotateVector(clampedLocal).add(stat.position);
        }

        // Stabilize angular velocity only when fully centered flat on top face
        if (isTopFace && !isOverEdge && contactCount >= 3) {
            dyn.angularVelocity = dyn.angularVelocity.scale(0.85f);
        }

        // 3. Impulse Resolution
        Vector3 rDyn = contactPoint.sub(dyn.position);
        Vector3 vContact = dyn.linearVelocity.add(dyn.angularVelocity.cross(rDyn));
        float vNormal = vContact.dot(worldNormal);

        if (vNormal < 0.0f) {
            float e = (Math.abs(vNormal) > 1.0f) ? dyn.restitution : 0.0f;

            Vector3 rCrossN = rDyn.cross(worldNormal);
            Vector3 invI_rCrossN = dyn.applyInvInertiaWorld(rCrossN);
            float angularFactor = invI_rCrossN.cross(rDyn).dot(worldNormal);

            float j = -(1.0f + e) * vNormal / (dyn.invMass + angularFactor);
            dyn.applyImpulseAtPoint(worldNormal.scale(j), contactPoint);

            // Platform Friction
            Vector3 vTangent = vContact.sub(worldNormal.scale(vNormal));
            float tangentSpeed = vTangent.length();
            if (tangentSpeed > 0.01f) {
                Vector3 tangentDir = vTangent.normalize();
                float jFriction = -vContact.dot(tangentDir) / (dyn.invMass + angularFactor);
                jFriction = Math.max(-j * dyn.friction, Math.min(j * dyn.friction, jFriction));
                dyn.applyImpulseAtPoint(tangentDir.scale(jFriction), contactPoint);
            }
        }
    }

    private void resolveSATBoxCollision(GameObject aObj, RigidBody3D a, GameObject bObj, RigidBody3D b) {
        Transform tA = aObj.getTransform();
        Transform tB = bObj.getTransform();

        Vector3 halfA = new Vector3(tA.scaleX * 0.5f, tA.scaleY * 0.5f, tA.scaleZ * 0.5f);
        Vector3 halfB = new Vector3(tB.scaleX * 0.5f, tB.scaleY * 0.5f, tB.scaleZ * 0.5f);

        Vector3 axA0 = a.orientation.rotateVector(new Vector3(1, 0, 0)).normalize();
        Vector3 axA1 = a.orientation.rotateVector(new Vector3(0, 1, 0)).normalize();
        Vector3 axA2 = a.orientation.rotateVector(new Vector3(0, 0, 1)).normalize();

        Vector3 axB0 = b.orientation.rotateVector(new Vector3(1, 0, 0)).normalize();
        Vector3 axB1 = b.orientation.rotateVector(new Vector3(0, 1, 0)).normalize();
        Vector3 axB2 = b.orientation.rotateVector(new Vector3(0, 0, 1)).normalize();

        Vector3 T = b.position.sub(a.position);

        Vector3[] axes = new Vector3[] {
            axA0, axA1, axA2,
            axB0, axB1, axB2,
            axA0.cross(axB0), axA0.cross(axB1), axA0.cross(axB2),
            axA1.cross(axB0), axA1.cross(axB1), axA1.cross(axB2),
            axA2.cross(axB0), axA2.cross(axB1), axA2.cross(axB2)
        };

        float minOverlapFace = Float.MAX_VALUE;
        Vector3 bestAxisFace = null;

        for (int k = 0; k < 6; k++) {
            Vector3 L = axes[k];
            if (L.lengthSquared() < 0.0001f) continue;
            L = L.normalize();

            float rA = halfA.x * Math.abs(axA0.dot(L)) + halfA.y * Math.abs(axA1.dot(L)) + halfA.z * Math.abs(axA2.dot(L));
            float rB = halfB.x * Math.abs(axB0.dot(L)) + halfB.y * Math.abs(axB1.dot(L)) + halfB.z * Math.abs(axB2.dot(L));

            float dist = Math.abs(T.dot(L));
            float overlap = (rA + rB) - dist;

            if (overlap <= 0.0001f) return;

            if (overlap < minOverlapFace) {
                minOverlapFace = overlap;
                bestAxisFace = L;
            }
        }

        float minOverlapEdge = Float.MAX_VALUE;
        Vector3 bestAxisEdge = null;

        for (int k = 6; k < 15; k++) {
            Vector3 L = axes[k];
            if (L.lengthSquared() < 0.0001f) continue;
            L = L.normalize();

            float rA = halfA.x * Math.abs(axA0.dot(L)) + halfA.y * Math.abs(axA1.dot(L)) + halfA.z * Math.abs(axA2.dot(L));
            float rB = halfB.x * Math.abs(axB0.dot(L)) + halfB.y * Math.abs(axB1.dot(L)) + halfB.z * Math.abs(axB2.dot(L));

            float dist = Math.abs(T.dot(L));
            float overlap = (rA + rB) - dist;

            if (overlap <= 0.0001f) return;

            if (overlap < minOverlapEdge) {
                minOverlapEdge = overlap;
                bestAxisEdge = L;
            }
        }

        Vector3 normal = (bestAxisEdge != null && minOverlapEdge < minOverlapFace * 0.4f) ? bestAxisEdge : bestAxisFace;
        float minOverlap = (normal == bestAxisEdge) ? minOverlapEdge : minOverlapFace;

        if (normal == null || minOverlap <= 0.0001f) return;

        if (T.dot(normal) > 0.0f) {
            normal = normal.scale(-1.0f);
        }

        float totalInvMass = a.invMass + b.invMass;
        if (totalInvMass > 0.0f && minOverlap > 0.001f) {
            Vector3 separation = normal.scale(minOverlap * 0.85f);
            if (a.bodyType == RigidBody3D.BodyType.DYNAMIC && b.bodyType == RigidBody3D.BodyType.DYNAMIC) {
                a.position = a.position.add(separation.scale(a.invMass / totalInvMass));
                b.position = b.position.sub(separation.scale(b.invMass / totalInvMass));
            } else if (a.bodyType == RigidBody3D.BodyType.DYNAMIC) {
                a.position = a.position.add(separation);
            } else if (b.bodyType == RigidBody3D.BodyType.DYNAMIC) {
                b.position = b.position.sub(separation);
            }
            syncTransformFromRigidBody(tA, a);
            syncTransformFromRigidBody(tB, b);
        }

        Vector3 contactSum = new Vector3(0, 0, 0);
        int contactCount = 0;

        Vector3[] localCornersA = new Vector3[] {
            new Vector3(-halfA.x, -halfA.y, -halfA.z),
            new Vector3( halfA.x, -halfA.y, -halfA.z),
            new Vector3(-halfA.x,  halfA.y, -halfA.z),
            new Vector3( halfA.x,  halfA.y, -halfA.z),
            new Vector3(-halfA.x, -halfA.y,  halfA.z),
            new Vector3( halfA.x, -halfA.y,  halfA.z),
            new Vector3(-halfA.x,  halfA.y,  halfA.z),
            new Vector3( halfA.x,  halfA.y,  halfA.z)
        };

        Quaternion invB = b.orientation.conjugate();
        for (Vector3 lcA : localCornersA) {
            Vector3 worldCornerA = a.orientation.rotateVector(lcA).add(a.position);
            Vector3 localInB = invB.rotateVector(worldCornerA.sub(b.position));

            if (Math.abs(localInB.x) <= halfB.x + 0.05f &&
                Math.abs(localInB.y) <= halfB.y + 0.05f &&
                Math.abs(localInB.z) <= halfB.z + 0.05f) {
                contactSum = contactSum.add(worldCornerA);
                contactCount++;
            }
        }

        Vector3 contactPoint = (contactCount > 0) ? contactSum.scale(1.0f / contactCount) : a.position.add(b.position).scale(0.5f);

        Vector3 rA = contactPoint.sub(a.position);
        Vector3 rB = contactPoint.sub(b.position);

        Vector3 vA = a.linearVelocity.add(a.angularVelocity.cross(rA));
        Vector3 vB = b.linearVelocity.add(b.angularVelocity.cross(rB));
        Vector3 vRel = vA.sub(vB);

        float vNormal = vRel.dot(normal);
        if (vNormal < 0.0f) {
            float e = (Math.abs(vNormal) > 1.0f) ? Math.min(a.restitution, b.restitution) : 0.0f;

            Vector3 rACrossN = rA.cross(normal);
            Vector3 rBCrossN = rB.cross(normal);

            Vector3 invI_rACrossN = a.applyInvInertiaWorld(rACrossN);
            Vector3 invI_rBCrossN = b.applyInvInertiaWorld(rBCrossN);

            float angularA = invI_rACrossN.cross(rA).dot(normal);
            float angularB = invI_rBCrossN.cross(rB).dot(normal);

            float j = -(1.0f + e) * vNormal / (totalInvMass + angularA + angularB);

            Vector3 impulse = normal.scale(j);
            if (a.bodyType == RigidBody3D.BodyType.DYNAMIC) a.applyImpulseAtPoint(impulse, contactPoint);
            if (b.bodyType == RigidBody3D.BodyType.DYNAMIC) b.applyImpulseAtPoint(impulse.scale(-1.0f), contactPoint);

            Vector3 vTangent = vRel.sub(normal.scale(vNormal));
            float tangentSpeed = vTangent.length();
            if (tangentSpeed > 0.01f) {
                Vector3 tangentDir = vTangent.normalize();
                float frictionCoeff = Math.min(a.friction, b.friction);
                float jFriction = -vRel.dot(tangentDir) / (totalInvMass + angularA + angularB);
                jFriction = Math.max(-j * frictionCoeff, Math.min(j * frictionCoeff, jFriction));

                Vector3 frictionImpulse = tangentDir.scale(jFriction);
                if (a.bodyType == RigidBody3D.BodyType.DYNAMIC) a.applyImpulseAtPoint(frictionImpulse, contactPoint);
                if (b.bodyType == RigidBody3D.BodyType.DYNAMIC) b.applyImpulseAtPoint(frictionImpulse.scale(-1.0f), contactPoint);
            }
        }
    }

    public void syncTransformFromRigidBody(Transform transform, RigidBody3D body) {
        transform.posX = body.position.x;
        transform.posY = body.position.y;
        transform.posZ = body.position.z;

        transform.rotationQuaternion = body.orientation;

        Vector3 euler = body.orientation.toEuler();
        transform.rotX = euler.x;
        transform.rotY = euler.y;
        transform.rotZ = euler.z;
    }

    public void syncRigidBodyFromTransform(RigidBody3D body, Transform transform) {
        body.position.set(transform.posX, transform.posY, transform.posZ);
        body.orientation = Quaternion.fromEuler(transform.rotX, transform.rotY, transform.rotZ);
        transform.rotationQuaternion = body.orientation;
        body.updateMassProperties(body.mass, new Vector3(transform.scaleX, transform.scaleY, transform.scaleZ));
    }
}