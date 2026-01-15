# Device Simulator - Simulátor laboratorního přístroje

Tento skript simuluje laboratorní přístroj s API rozhraním, který odesílá naměřená data do systému CenAgriVet.

## Instalace

```bash
cd scripts/device-simulator
pip install -r requirements.txt
```

## Použití

### Základní spuštění
```bash
python device_simulator.py --api-key YOUR_API_KEY --device-code ZETASIZER_01
```

### S vlastním intervalem (10 sekund)
```bash
python device_simulator.py --api-key YOUR_API_KEY --device-code TEMP_SENSOR --interval 10
```

### Omezený počet iterací (5 měření)
```bash
python device_simulator.py --api-key YOUR_API_KEY --device-code PH_METER --iterations 5
```

### Plná konfigurace
```bash
python device_simulator.py \
    --url http://localhost:3000 \
    --api-key abc123def456 \
    --device-code ZETASIZER_01 \
    --project-id 1 \
    --template-id 5 \
    --interval 5
```

## Parametry

| Parametr | Povinný | Popis | Default |
|----------|---------|-------|---------|
| `--url` | Ne | Base URL backendu | http://localhost:3000 |
| `--api-key` | **Ano** | API klíč přístroje | - |
| `--device-code` | **Ano** | Kód přístroje v systému | - |
| `--project-id` | Ne | ID projektu | 1 |
| `--template-id` | Ne | ID šablony měření | None |
| `--interval` | Ne | Interval mezi měřeními (s) | 5 |
| `--iterations` | Ne | Max. počet iterací | ∞ |

## Simulovaná data

Skript generuje náhodná měření:
- **Teplota**: 20.0 - 25.0 °C
- **pH**: 6.5 - 7.5
- **Vodivost**: 100.0 - 500.0 µS/cm

## Ukázkový výstup

```
============================================================
  CenAgriVet Device Simulator
============================================================
  Server:      http://localhost:3000
  Device:      ZETASIZER_01
  Project ID:  1
  Interval:    5s
============================================================
[HEALTH] Status: UP, API Key Valid: True

Spouštím simulaci (Ctrl+C pro ukončení)...

--- Iterace 1 (14:32:15) ---
[DATA] Teplota=22.45°C, pH=7.123, Vodivost=342.5µS/cm
[OK] Měření #42 úspěšně uloženo
[WAIT] Čekám 5s...
```
