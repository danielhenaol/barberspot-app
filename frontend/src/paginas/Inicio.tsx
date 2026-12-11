import { Link } from 'react-router-dom'

const PASOS = [
  { titulo: 'Elige', texto: 'Tu barbero y el servicio que quieres.' },
  { titulo: 'Escoge', texto: 'Un horario libre que te sirva.' },
  { titulo: 'Confirma', texto: 'Recibes un correo con tu cita.' },
]

export function Inicio() {
  return (
    <>
      <section className="portada">
        <h1>Tu cita en la barbería, sin llamadas.</h1>
        <p>Reserva desde el celular en menos de un minuto. El pago se hace en el local.</p>
        <Link to="/reservar" className="boton boton-principal">
          Reservar mi cita
        </Link>
      </section>

      <section aria-labelledby="como-funciona">
        <h2 id="como-funciona">Así de fácil</h2>
        <ol className="pasos">
          {PASOS.map((paso) => (
            <li key={paso.titulo}>
              <strong>{paso.titulo}</strong>
              <span>{paso.texto}</span>
            </li>
          ))}
        </ol>
      </section>
    </>
  )
}
