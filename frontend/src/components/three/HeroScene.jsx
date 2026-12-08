import { ContactShadows, Float, RoundedBox, Sparkles } from '@react-three/drei'
import { Canvas, useFrame, useThree } from '@react-three/fiber'
import { useRef, useState } from 'react'
import { MathUtils } from 'three'

// All models are built from basic shapes, so nothing is downloaded at runtime.

function Material({ color, ...props }) {
  return <meshStandardMaterial color={color} roughness={0.35} metalness={0.35} {...props} />
}

function Laptop() {
  return (
    <group>
      <RoundedBox args={[2.2, 0.12, 1.5]} radius={0.05}>
        <Material color="#cbd5e1" />
      </RoundedBox>
      <mesh position={[0, 0.07, 0.15]} rotation={[-Math.PI / 2, 0, 0]}>
        <planeGeometry args={[1.8, 0.8]} />
        <Material color="#334155" />
      </mesh>
      {/* Screen, hinged at the back edge */}
      <group position={[0, 0.04, -0.72]} rotation={[-0.18, 0, 0]}>
        <RoundedBox args={[2.2, 1.45, 0.08]} radius={0.04} position={[0, 0.74, 0]}>
          <Material color="#94a3b8" />
        </RoundedBox>
        <mesh position={[0, 0.74, 0.045]}>
          <planeGeometry args={[2.02, 1.27]} />
          <meshStandardMaterial color="#0f766e" emissive="#14b8a6" emissiveIntensity={0.6} />
        </mesh>
        {[0.32, 0.08, -0.16].map((y, i) => (
          <mesh key={y} position={[-0.35 + i * 0.12, 0.74 + y, 0.05]}>
            <planeGeometry args={[1 - i * 0.18, 0.08]} />
            <meshBasicMaterial color={i === 0 ? '#fbbf4c' : '#ccfbf1'} />
          </mesh>
        ))}
      </group>
    </group>
  )
}

function CameraModel() {
  return (
    <group>
      <RoundedBox args={[1.25, 0.8, 0.55]} radius={0.1}>
        <Material color="#334155" />
      </RoundedBox>
      <RoundedBox args={[0.45, 0.2, 0.4]} radius={0.05} position={[0, 0.47, 0]}>
        <Material color="#475569" />
      </RoundedBox>
      <mesh position={[0, 0, 0.42]} rotation={[Math.PI / 2, 0, 0]}>
        <cylinderGeometry args={[0.3, 0.33, 0.32, 32]} />
        <Material color="#1e293b" />
      </mesh>
      <mesh position={[0, 0, 0.59]}>
        <circleGeometry args={[0.21, 32]} />
        <meshStandardMaterial color="#38bdf8" metalness={0.9} roughness={0.1} />
      </mesh>
      <mesh position={[0.42, 0.45, 0]}>
        <cylinderGeometry args={[0.09, 0.09, 0.1, 24]} />
        <Material color="#fbbf4c" />
      </mesh>
    </group>
  )
}

function Books() {
  const stack = [
    { color: '#f59e0b', y: -0.25, turn: 0.1 },
    { color: '#14b8a6', y: 0, turn: -0.18 },
    { color: '#fb7185', y: 0.25, turn: 0.06 },
  ]
  return (
    <group>
      {stack.map((book) => (
        <group key={book.color} position={[0, book.y, 0]} rotation={[0, book.turn, 0]}>
          <RoundedBox args={[1.15, 0.22, 0.82]} radius={0.03}>
            <Material color={book.color} metalness={0.05} />
          </RoundedBox>
          <mesh position={[0.04, 0, 0.02]}>
            <boxGeometry args={[1.12, 0.14, 0.8]} />
            <meshStandardMaterial color="#f8fafc" />
          </mesh>
        </group>
      ))}
    </group>
  )
}

function Projector() {
  return (
    <group>
      <RoundedBox args={[1.35, 0.5, 0.95]} radius={0.12}>
        <Material color="#e2e8f0" />
      </RoundedBox>
      <mesh position={[0.3, 0, 0.52]} rotation={[Math.PI / 2, 0, 0]}>
        <cylinderGeometry args={[0.19, 0.19, 0.14, 32]} />
        <Material color="#1e293b" />
      </mesh>
      <mesh position={[0.3, 0, 0.6]}>
        <circleGeometry args={[0.13, 32]} />
        <meshBasicMaterial color="#fde68a" />
      </mesh>
      {[-0.45, -0.3, -0.15].map((x) => (
        <mesh key={x} position={[x, 0, 0.481]}>
          <planeGeometry args={[0.06, 0.28]} />
          <meshBasicMaterial color="#64748b" />
        </mesh>
      ))}
    </group>
  )
}

function Flask() {
  return (
    <group>
      <mesh position={[0, -0.15, 0]}>
        <cylinderGeometry args={[0.16, 0.55, 0.75, 32]} />
        <meshStandardMaterial color="#a5f3fc" transparent opacity={0.4} roughness={0.05} />
      </mesh>
      <mesh position={[0, -0.34, 0]}>
        <cylinderGeometry args={[0.35, 0.5, 0.34, 32]} />
        <meshStandardMaterial color="#2dd4bf" emissive="#0d9488" emissiveIntensity={0.5} />
      </mesh>
      <mesh position={[0, 0.38, 0]}>
        <cylinderGeometry args={[0.16, 0.16, 0.34, 32]} />
        <meshStandardMaterial color="#a5f3fc" transparent opacity={0.4} roughness={0.05} />
      </mesh>
      <mesh position={[0, 0.55, 0]} rotation={[Math.PI / 2, 0, 0]}>
        <torusGeometry args={[0.17, 0.035, 12, 32]} />
        <Material color="#e2e8f0" />
      </mesh>
    </group>
  )
}

const items = [
  { name: 'Laptops', Model: Laptop, position: [0, -0.35, 0.4], rotation: [0.12, -0.4, 0] },
  { name: 'Cameras', Model: CameraModel, position: [-2.15, 1.15, -0.4], rotation: [0.1, 0.5, 0.1] },
  { name: 'Books', Model: Books, position: [2.15, 1.05, -0.5], rotation: [0.45, -0.5, -0.1] },
  { name: 'Projectors', Model: Projector, position: [2.1, -1.35, 0.2], rotation: [0.3, -0.55, 0] },
  { name: 'Lab equipment', Model: Flask, position: [-2.1, -1.2, 0.3], rotation: [0.1, 0, -0.2] },
]

/** Floats an object, enlarges it on hover and spins it on click. */
function Interactive({ item, onHover }) {
  const ref = useRef(null)
  const spin = useRef(0)
  const [hovered, setHovered] = useState(false)
  const { Model, name, position, rotation } = item

  useFrame((_, delta) => {
    const group = ref.current
    const scale = MathUtils.damp(group.scale.x, hovered ? 1.15 : 1, 8, delta)
    group.scale.setScalar(scale)
    group.rotation.y = MathUtils.damp(group.rotation.y, spin.current, 4, delta)
  })

  function hover(event, value) {
    event.stopPropagation()
    setHovered(value)
    onHover(value ? name : null)
    document.body.style.cursor = value ? 'pointer' : ''
  }

  return (
    <group position={position}>
      <Float speed={1.8} rotationIntensity={0.35} floatIntensity={0.7}>
        <group
          ref={ref}
          onPointerOver={(event) => hover(event, true)}
          onPointerOut={(event) => hover(event, false)}
          onClick={(event) => {
            event.stopPropagation()
            spin.current += Math.PI * 2
          }}
        >
          <group rotation={rotation}>
            <Model />
          </group>
        </group>
      </Float>
    </group>
  )
}

/** Scales the scene to the canvas and turns it gently towards the pointer. */
function Rig({ animated, children }) {
  const ref = useRef(null)
  const width = useThree((state) => state.viewport.width)
  const height = useThree((state) => state.viewport.height)
  const scale = Math.min(1.05, width / 6.4, height / 4.6)

  useFrame((state, delta) => {
    if (!animated) return
    const group = ref.current
    group.rotation.y = MathUtils.damp(group.rotation.y, state.pointer.x * 0.28, 3, delta)
    group.rotation.x = MathUtils.damp(group.rotation.x, -state.pointer.y * 0.14, 3, delta)
  })

  return (
    <group ref={ref} scale={scale}>
      {children}
    </group>
  )
}

export default function HeroScene({ active, animated, onHover }) {
  // Stop rendering when scrolled away; render only on demand for reduced motion.
  const frameloop = !active ? 'never' : animated ? 'always' : 'demand'

  return (
    <Canvas
      frameloop={frameloop}
      dpr={[1, 1.75]}
      camera={{ position: [0, 0, 7.5], fov: 40 }}
      style={{ touchAction: 'pan-y' }}
    >
      <ambientLight intensity={0.8} />
      <directionalLight position={[4, 5, 6]} intensity={2.2} />
      <pointLight position={[-4, 1, 2]} intensity={30} color="#2dd4bf" />
      <pointLight position={[4, -2, 2]} intensity={24} color="#fbbf4c" />

      <Rig animated={animated}>
        {items.map((item) => (
          <Interactive key={item.name} item={item} onHover={onHover} />
        ))}
        <mesh rotation={[Math.PI / 2.25, 0, 0]} position={[0, -0.1, -0.6]}>
          <torusGeometry args={[2.75, 0.012, 8, 128]} />
          <meshBasicMaterial color="#2dd4bf" transparent opacity={0.45} />
        </mesh>
        <Sparkles count={45} scale={[7, 4.5, 2]} size={2.5} speed={animated ? 0.35 : 0} color="#99f6e4" />
      </Rig>

      <ContactShadows position={[0, -2.35, 0]} opacity={0.45} scale={10} blur={2.6} far={4} />
    </Canvas>
  )
}
