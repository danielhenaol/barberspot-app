# BarberSpot - Frontend

Aplicacion web (React + Vite + TypeScript), pensada primero para celular.

## Comandos

```
npm ci          # instalar dependencias
npm run dev     # servidor local en http://localhost:5173
npm test        # pruebas
npm run lint    # revision de codigo
npm run build   # version de produccion en dist/
```

En desarrollo, las llamadas a `/api` y `/actuator` se reenvian al backend en
`http://localhost:8080` (ver `vite.config.ts`).

## Variables de entorno

| Variable | Para que sirve |
|---|---|
| `VITE_API_URL` | Direccion del backend. Vacia = mismo origen. |
| `VITE_RUTA_SALUD` | Ruta que responde 200 cuando el backend esta despierto. |
