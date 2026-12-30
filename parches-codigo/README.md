# Parches de código — Saint Seiya: The Hades Android v1.0

Base: https://github.com/matpdev/SaintSeiyaRecomp, commit `0dd5252`.

Aplicar el parche nativo Android sobre esa base:

```bash
git apply parche-saintseiya-android-v1.0.patch
```

El parche está verificado con `git apply --check --reverse` sobre el
árbol que produjo la v1.0 confirmada en Retroid Pocket 5. La app
Android completa (importador BYOF, selector de perfil con Calidad x3
recomendado y por defecto, actividades y manifiesto) va en `app/`, y
los scripts de compilación y empaquetado en `build-native.sh` y
`build-apk.sh`. Sin datos del disco, sin APK y sin clave de firma:
quien recompile firmará con su propia clave.
