"""Dibuja los contadores del README con los datos de los releases de GitHub.

Uso: contador.py releases.json carpeta
"""
import json
import sys
from pathlib import Path

# Anchos aproximados en px de Verdana a 11 px. textLength ajusta la diferencia.
ANCHOS = {".": 4, " ": 4, "i": 3, "l": 3, "1": 7, "r": 5, "s": 6, "v": 7, "c": 6, "w": 9}

# Descargas de los releases viejos que borra el dueño (28-12-2026), para que el total no baje.
# Solo se suman si el release ya no está publicado.
BORRADOS = {
    "v1.0.2": 3, "v1.0.3": 2, "v1.0.4": 2, "v1.0.5": 2, "v1.0.6": 3,
    "v1.0.7": 2, "v1.0.8": 1, "v1.0.9": 2, "v1.0.10": 3, "v1.0.11": 2,
    "v1.0.12": 2, "v1.0.13": 2, "v1.0.14": 2, "v1.0.15": 4,
}


# Descargas que hicieron las pruebas del 1-1-2027 al bajar estos releases; no son de personas.
PRUEBAS = {"v1.0.24": 27, "v1.0.25": 64}


def ancho(texto):
    return sum(ANCHOS.get(c, 7) for c in texto)


def insignia(etiqueta, valor):
    a, b = ancho(etiqueta), ancho(valor)
    izq, der = a + 12, b + 12
    total = izq + der
    letras = "".join(
        f'<text x="{x}" y="14" textLength="{n}">{t}</text>'
        for x, n, t in ((6, a, etiqueta), (izq + 6, b, valor))
    )
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{total}" height="20" role="img" '
        f'aria-label="{etiqueta}: {valor}"><title>{etiqueta}: {valor}</title>'
        f'<clipPath id="r"><rect width="{total}" height="20" rx="3"/></clipPath>'
        f'<g clip-path="url(#r)"><rect width="{izq}" height="20" fill="#555"/>'
        f'<rect x="{izq}" width="{der}" height="20" fill="#0F3833"/></g>'
        f'<g fill="#fff" font-family="Verdana,DejaVu Sans,Geneva,sans-serif" font-size="11">{letras}</g></svg>\n'
    )


def main():
    # gh api --paginate --slurp entrega una lista de páginas.
    releases = [r for pagina in json.load(open(sys.argv[1])) for r in pagina if not r["draft"]]
    if not releases:
        sys.exit("Sin releases: se conserva el contador anterior.")
    publicados = {r["tag_name"] for r in releases}
    descargas = sum(a["download_count"] for r in releases for a in r["assets"])
    descargas -= sum(n for v, n in PRUEBAS.items() if v in publicados)
    total = str(descargas + sum(n for v, n in BORRADOS.items() if v not in publicados))
    version = next(r["tag_name"] for r in releases if not r["prerelease"])
    carpeta = Path(sys.argv[2])
    carpeta.mkdir(parents=True, exist_ok=True)
    for nombre, etiqueta, valor in (
        ("descargas-es", "descargas", total),
        ("descargas-en", "downloads", total),
        ("version-es", "versión", version),
        ("version-en", "version", version),
    ):
        (carpeta / f"{nombre}.svg").write_text(insignia(etiqueta, valor), encoding="utf-8")
    print(total, version)


main()
