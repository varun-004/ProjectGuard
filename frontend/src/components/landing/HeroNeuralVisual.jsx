import React, { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import HeroNeuralStaticFallback from './HeroNeuralStaticFallback';

function resolveThemeColor(varName, fallbackVarName) {
    if (typeof window === 'undefined' || !document?.documentElement) {
        return new THREE.Color();
    }
    const styles = getComputedStyle(document.documentElement);
    const val = styles.getPropertyValue(varName).trim()
        || (fallbackVarName ? styles.getPropertyValue(fallbackVarName).trim() : '');
    const color = new THREE.Color();
    if (val) {
        try {
            color.set(val);
        } catch {
            // Leave default white if CSS parser encounters non-hex
        }
    }
    return color;
}

/**
 * Lazy-loaded Three.js 3D neural-network visualization representing
 * Project Intelligence, Planning, and Risk telemetry.
 * Automatically degrades to HeroNeuralStaticFallback if WebGL is unavailable.
 */
export default function HeroNeuralVisual({ className = '' }) {
    const mountRef = useRef(null);
    const [webglFailed, setWebglFailed] = useState(false);

    useEffect(() => {
        const container = mountRef.current;
        if (!container) return;

        let renderer;
        let rafId = null;
        let observer = null;

        try {
            const width = Math.max(container.clientWidth || 480, 320);
            const height = Math.max(container.clientHeight || 360, 280);

            renderer = new THREE.WebGLRenderer({
                antialias: true,
                alpha: true,
                powerPreference: 'low-power',
            });
            renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
            renderer.setSize(width, height, false);
            renderer.domElement.setAttribute('aria-hidden', 'true');
            renderer.domElement.className = 'w-full h-full block';

            container.innerHTML = '';
            container.appendChild(renderer.domElement);

            const scene = new THREE.Scene();
            const camera = new THREE.PerspectiveCamera(36, width / height, 0.1, 100);
            camera.position.set(0, 0, 5.85);

            const cPrimary = resolveThemeColor('--color-primary');
            const cAccent = resolveThemeColor('--color-accent');
            const cLight = resolveThemeColor('--color-brand-200');
            const cWhite = resolveThemeColor('--color-ink-on-dark');

            const ambientLight = new THREE.AmbientLight(cWhite, 0.85);
            scene.add(ambientLight);

            const indigoLight = new THREE.PointLight(cPrimary, 14, 18);
            indigoLight.position.set(-3.2, 2.2, 4.5);
            scene.add(indigoLight);

            const violetLight = new THREE.PointLight(cAccent, 16, 18);
            violetLight.position.set(3.2, -1.6, 4.0);
            scene.add(violetLight);

            const graphGroup = new THREE.Group();
            scene.add(graphGroup);

            // Deterministic pseudo-random seeded generator for balanced cluster geometry
            let seed = 42;
            const rand = () => {
                seed = (seed * 16807) % 2147483647;
                return (seed - 1) / 2147483646;
            };

            const clusters = [
                { cx: -1.85, spread: [0.68, 1.12, 0.85], count: 14, color: cPrimary },
                { cx: 0.0, spread: [0.85, 1.24, 0.95], count: 16, color: cAccent },
                { cx: 1.85, spread: [0.68, 1.12, 0.85], count: 14, color: cLight },
            ];

            const nodePositions = [];
            const nodeMeshes = [];
            const nodeGeo = new THREE.SphereGeometry(0.08, 16, 16);
            const haloGeo = new THREE.SphereGeometry(0.155, 12, 12);

            const matCache = [];
            clusters.forEach((cluster) => {
                const mat = new THREE.MeshStandardMaterial({
                    color: cluster.color,
                    emissive: cluster.color,
                    emissiveIntensity: 0.65,
                    roughness: 0.25,
                    metalness: 0.2,
                });
                const haloMat = new THREE.MeshBasicMaterial({
                    color: cluster.color,
                    transparent: true,
                    opacity: 0.16,
                });
                matCache.push(mat, haloMat);

                for (let i = 0; i < cluster.count; i += 1) {
                    const x = cluster.cx + (rand() - 0.5) * cluster.spread[0] * 2;
                    const y = (rand() - 0.5) * cluster.spread[1] * 2;
                    const z = (rand() - 0.5) * cluster.spread[2] * 2;
                    const pos = new THREE.Vector3(x, y, z);
                    nodePositions.push({ pos, basePos: pos.clone(), phase: rand() * Math.PI * 2 });

                    const sphere = new THREE.Mesh(nodeGeo, mat);
                    sphere.position.copy(pos);
                    const halo = new THREE.Mesh(haloGeo, haloMat);
                    sphere.add(halo);
                    graphGroup.add(sphere);
                    nodeMeshes.push(sphere);
                }
            });

            // Connect nearby intra-cluster and cross-stage edges
            const edgePositions = [];
            for (let i = 0; i < nodePositions.length; i += 1) {
                for (let j = i + 1; j < nodePositions.length; j += 1) {
                    const dist = nodePositions[i].basePos.distanceTo(nodePositions[j].basePos);
                    if (dist < 2.25) {
                        edgePositions.push(
                            nodePositions[i].basePos.x, nodePositions[i].basePos.y, nodePositions[i].basePos.z,
                            nodePositions[j].basePos.x, nodePositions[j].basePos.y, nodePositions[j].basePos.z,
                        );
                    }
                }
            }

            const lineGeo = new THREE.BufferGeometry();
            lineGeo.setAttribute('position', new THREE.Float32BufferAttribute(edgePositions, 3));
            const lineMat = new THREE.LineBasicMaterial({
                color: cLight,
                transparent: true,
                opacity: 0.28,
            });
            const lines = new THREE.LineSegments(lineGeo, lineMat);
            graphGroup.add(lines);

            // Subtle drifting background particle field framed evenly across viewport
            const particleCount = 95;
            const particleArr = new Float32Array(particleCount * 3);
            for (let i = 0; i < particleCount; i += 1) {
                particleArr[i * 3] = (rand() - 0.5) * 6.8;
                particleArr[i * 3 + 1] = (rand() - 0.5) * 3.8;
                particleArr[i * 3 + 2] = (rand() - 0.5) * 3.2 - 0.6;
            }
            const particleGeo = new THREE.BufferGeometry();
            particleGeo.setAttribute('position', new THREE.BufferAttribute(particleArr, 3));
            const particleMat = new THREE.PointsMaterial({
                color: cLight,
                size: 0.04,
                transparent: true,
                opacity: 0.42,
            });
            const particles = new THREE.Points(particleGeo, particleMat);
            scene.add(particles);

            let pointerX = 0;
            let pointerY = 0;
            const onPointerMove = (e) => {
                const rect = container.getBoundingClientRect();
                if (!rect.width || !rect.height) return;
                pointerX = ((e.clientX - rect.left) / rect.width - 0.5) * 0.34;
                pointerY = ((e.clientY - rect.top) / rect.height - 0.5) * -0.22;
            };
            window.addEventListener('pointermove', onPointerMove, { passive: true });

            if (typeof ResizeObserver !== 'undefined') {
                observer = new ResizeObserver((entries) => {
                    const entry = entries[0];
                    if (!entry) return;
                    const w = Math.max(entry.contentRect.width, 280);
                    const h = Math.max(entry.contentRect.height, 260);
                    camera.aspect = w / h;
                    camera.updateProjectionMatrix();
                    renderer.setSize(w, h, false);
                });
                observer.observe(container);
            }

            const clock = new THREE.Clock();
            const animate = () => {
                const elapsed = clock.getElapsedTime();

                // Gentle rotational motion + smooth pointer parallax
                const targetRotY = elapsed * 0.12 + pointerX;
                const targetRotX = Math.sin(elapsed * 0.25) * 0.06 + pointerY;
                graphGroup.rotation.y += (targetRotY - graphGroup.rotation.y) * 0.05;
                graphGroup.rotation.x += (targetRotX - graphGroup.rotation.x) * 0.05;

                particles.rotation.y = -elapsed * 0.03;

                // Subtle vertical breathing per node
                for (let i = 0; i < nodeMeshes.length; i += 1) {
                    const np = nodePositions[i];
                    nodeMeshes[i].position.y = np.basePos.y + Math.sin(elapsed * 1.1 + np.phase) * 0.045;
                }

                renderer.render(scene, camera);
                rafId = requestAnimationFrame(animate);
            };
            rafId = requestAnimationFrame(animate);

            return () => {
                if (rafId) cancelAnimationFrame(rafId);
                window.removeEventListener('pointermove', onPointerMove);
                if (observer) observer.disconnect();
                nodeGeo.dispose();
                haloGeo.dispose();
                lineGeo.dispose();
                lineMat.dispose();
                particleGeo.dispose();
                particleMat.dispose();
                matCache.forEach((m) => m.dispose());
                renderer.dispose();
            };
        } catch {
            setWebglFailed(true);
        }
        return undefined;
    }, []);

    if (webglFailed) {
        return <HeroNeuralStaticFallback className={className} />;
    }

    return (
        <div
            className={`relative w-full h-[310px] sm:h-[360px] rounded-panel bg-sidebar-hover/60 border border-sidebar-active overflow-hidden flex flex-col justify-between p-4 sm:p-5 ${className}`}
        >
            <div className="relative z-10 flex items-center justify-between gap-2 text-xs text-ink-secondary-on-dark pointer-events-none">
                <span className="inline-flex items-center gap-2 font-medium text-ink-on-dark">
                    <span className="w-2 h-2 rounded-full bg-accent" aria-hidden="true" />
                    3D Project Intelligence Graph
                </span>
                <span className="px-2.5 py-0.5 rounded-full bg-sidebar-active text-ink-secondary-on-dark font-medium">
                    Intelligence · Plan · Risk
                </span>
            </div>

            <div
                ref={mountRef}
                aria-hidden="true"
                className="absolute inset-0 w-full h-full"
            />

            <div className="relative z-10 grid grid-cols-3 gap-2 pt-2 border-t border-sidebar-active/80 text-[11px] font-medium text-ink-secondary-on-dark pointer-events-none">
                <span>01 · Skill &amp; Stack Fit</span>
                <span className="text-center">02 · Effort &amp; Plan</span>
                <span className="text-right">03 · Risk &amp; Evidence</span>
            </div>
        </div>
    );
}

