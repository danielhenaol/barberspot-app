import { Route, Routes } from 'react-router-dom'

import { Encabezado } from './componentes/Encabezado'
import { EstadoServidor } from './componentes/EstadoServidor'
import { useEstadoServidor } from './hooks/useEstadoServidor'
import { Inicio } from './paginas/Inicio'
import { NoEncontrada } from './paginas/NoEncontrada'
import { Proximamente } from './paginas/Proximamente'

export default function App() {
  const { estado, reintentar } = useEstadoServidor()

  return (
    <>
      <Encabezado />
      <main className="contenedor contenido-principal">
        <EstadoServidor estado={estado} alReintentar={reintentar} />
        <Routes>
          <Route path="/" element={<Inicio />} />
          <Route path="/reservar" element={<Proximamente titulo="Reservar cita" />} />
          <Route path="/ingresar" element={<Proximamente titulo="Ingresar" />} />
          <Route path="*" element={<NoEncontrada />} />
        </Routes>
      </main>
      <footer className="pie contenedor">
        <small>BarberSpot · Proyecto de portafolio</small>
      </footer>
    </>
  )
}
