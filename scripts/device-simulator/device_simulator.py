#!/usr/bin/env python3
"""
Device Simulator - Simulátor laboratorního přístroje.

V tomhle skriptu je implementována simulace laboratorního přístroje, který
odesílá naměřená data do systému CenAgriVet přes REST API. Může být
použito pro testování integračního endpointu /api/v1/device-integration/ingest.

Použití:
    python device_simulator.py --api-key YOUR_API_KEY --device-code ZETASIZER_01

Autor: Kristina Nazarjanová - Diplomová práce - CenAgriVet
"""

import argparse
import random
import time
import sys
from datetime import datetime
from typing import Optional

try:
    import requests
except ImportError:
    print("Chyba: Knihovna 'requests' není nainstalována.")
    print("Nainstalujte ji příkazem: pip install requests")
    sys.exit(1)


class DeviceSimulator:
    """Simulátor laboratorního přístroje s API rozhraním."""

    def __init__(
        self,
        base_url: str,
        api_key: str,
        device_code: str,
        project_id: int,
        template_id: Optional[int] = None,
    ):
        self.base_url = base_url.rstrip("/")
        self.api_key = api_key
        self.device_code = device_code
        self.project_id = project_id
        self.template_id = template_id
        self.session = requests.Session()
        self.session.headers.update({
            "X-Device-Api-Key": api_key,
            "Content-Type": "application/json",
        })

    def check_health(self) -> bool:
        """Ověří dostupnost integračního API."""
        try:
            response = self.session.get(
                f"{self.base_url}/api/v1/device-integration/health",
                timeout=5,
            )
            data = response.json()
            print(f"[HEALTH] Status: {data.get('status')}, API Key Valid: {data.get('apiKeyValid')}")
            return data.get("status") == "UP" and data.get("apiKeyValid", False)
        except Exception as e:
            print(f"[ERROR] Health check selhal: {e}")
            return False

    def generate_measurement_data(self) -> dict:
        """
        Generuje simulovaná naměřená data.
        
        Simuluje typická měření z laboratorního přístroje:
        - Teplota (20-25 °C)
        - pH (6.5-7.5)
        - Vodivost (100-500 µS/cm)
        """
        timestamp = int(datetime.now().timestamp() * 1000)
        
        return {
            "deviceCode": self.device_code,
            "projectId": self.project_id,
            "templateId": self.template_id,
            "timestamp": timestamp,
            "measurementType": "DEVICE_API",
            "measuredBy": "DEVICE_SIMULATOR",
            "note": f"Automatické měření ze simulátoru - {datetime.now().isoformat()}",
            "values": [
                {
                    "name": "Teplota",
                    "type": "float",
                    "numberValue": round(random.uniform(20.0, 25.0), 2),
                    "recordIndex": 1,
                    "blockIndex": 1,
                },
                {
                    "name": "pH",
                    "type": "float",
                    "numberValue": round(random.uniform(6.5, 7.5), 3),
                    "recordIndex": 1,
                    "blockIndex": 1,
                },
                {
                    "name": "Vodivost",
                    "type": "float",
                    "numberValue": round(random.uniform(100.0, 500.0), 1),
                    "recordIndex": 1,
                    "blockIndex": 1,
                },
            ],
        }

    def send_measurement(self, data: dict, use_async: bool = False) -> bool:
        """Odešle měření na backend."""
        endpoint = "/api/v1/device-integration/ingest-async" if use_async else "/api/v1/device-integration/ingest"
        
        try:
            response = self.session.post(
                f"{self.base_url}{endpoint}",
                json=data,
                timeout=10,
            )
            
            if use_async and response.status_code == 202:
                result = response.json()
                job_id = result.get("jobId", "?")
                print(f"[ASYNC] Job {job_id} přijat ke zpracování")
                return True
            elif response.status_code == 201:
                result = response.json()
                measurement_id = result.get("content", {}).get("id", "?")
                print(f"[OK] Měření #{measurement_id} úspěšně uloženo")
                return True
            else:
                print(f"[ERROR] HTTP {response.status_code}: {response.text}")
                return False
                
        except requests.exceptions.Timeout:
            print("[ERROR] Timeout - server neodpovídá")
            return False
        except requests.exceptions.ConnectionError:
            print("[ERROR] Nelze se připojit k serveru")
            return False
        except Exception as e:
            print(f"[ERROR] Neočekávaná chyba: {e}")
            return False

    def run(self, interval_seconds: int = 5, max_iterations: Optional[int] = None, use_async: bool = False):
        """
        Spustí simulátor v nekonečné smyčce.
        
        Args:
            interval_seconds: Interval mezi měřeními v sekundách
            max_iterations: Maximální počet iterací (None = nekonečno)
            use_async: Použít asynchronní endpoint (pro vysokou zátěž)
        """
        print("=" * 60)
        print("  CenAgriVet Device Simulator")
        print("=" * 60)
        print(f"  Server:      {self.base_url}")
        print(f"  Device:      {self.device_code}")
        print(f"  Project ID:  {self.project_id}")
        print(f"  Interval:    {interval_seconds}s")
        print(f"  Async mode:  {'ANO' if use_async else 'NE'}")
        print("=" * 60)
        
        # Health check
        if not self.check_health():
            print("\n[WARN] Health check neprošel, pokračuji přesto...")
        
        print("\nSpouštím simulaci (Ctrl+C pro ukončení)...\n")
        
        iteration = 0
        success_count = 0
        fail_count = 0
        
        try:
            while max_iterations is None or iteration < max_iterations:
                iteration += 1
                print(f"\n--- Iterace {iteration} ({datetime.now().strftime('%H:%M:%S')}) ---")
                
                # Generování a odeslání dat
                data = self.generate_measurement_data()
                print(f"[DATA] Teplota={data['values'][0]['numberValue']}°C, "
                      f"pH={data['values'][1]['numberValue']}, "
                      f"Vodivost={data['values'][2]['numberValue']}µS/cm")
                
                if self.send_measurement(data, use_async=use_async):
                    success_count += 1
                else:
                    fail_count += 1
                
                # Čekání před dalším měřením
                if max_iterations is None or iteration < max_iterations:
                    print(f"[WAIT] Čekám {interval_seconds}s...")
                    time.sleep(interval_seconds)
                    
        except KeyboardInterrupt:
            print("\n\n[STOP] Simulace ukončena uživatelem")
        
        # Závěrečná statistika
        print("\n" + "=" * 60)
        print("  STATISTIKA")
        print("=" * 60)
        print(f"  Celkem iterací:  {iteration}")
        print(f"  Úspěšných:       {success_count}")
        print(f"  Neúspěšných:     {fail_count}")
        print("=" * 60)


def main():
    parser = argparse.ArgumentParser(
        description="Simulátor laboratorního přístroje pro CenAgriVet",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="""
Příklady použití:
  python device_simulator.py --api-key abc123 --device-code ZETASIZER_01
  python device_simulator.py --api-key abc123 --device-code TEMP_SENSOR --interval 10
  python device_simulator.py --api-key abc123 --device-code PH_METER --iterations 5
  python device_simulator.py --api-key abc123 --device-code ZETASIZER_01 --async
        """,
    )
    
    parser.add_argument(
        "--url",
        default="http://localhost:3000",
        help="Base URL backendu (default: http://localhost:3000)",
    )
    parser.add_argument(
        "--api-key",
        required=True,
        help="API klíč přístroje (povinný)",
    )
    parser.add_argument(
        "--device-code",
        required=True,
        help="Kód přístroje v systému (povinný)",
    )
    parser.add_argument(
        "--project-id",
        type=int,
        default=1,
        help="ID projektu pro ukládání měření (default: 1)",
    )
    parser.add_argument(
        "--template-id",
        type=int,
        default=None,
        help="ID šablony měření (volitelné)",
    )
    parser.add_argument(
        "--interval",
        type=int,
        default=5,
        help="Interval mezi měřeními v sekundách (default: 5)",
    )
    parser.add_argument(
        "--iterations",
        type=int,
        default=None,
        help="Maximální počet iterací (default: nekonečno)",
    )
    parser.add_argument(
        "--async",
        dest="use_async",
        action="store_true",
        help="Použít asynchronní endpoint (pro vysokou zátěž)",
    )
    
    args = parser.parse_args()
    
    simulator = DeviceSimulator(
        base_url=args.url,
        api_key=args.api_key,
        device_code=args.device_code,
        project_id=args.project_id,
        template_id=args.template_id,
    )
    
    simulator.run(
        interval_seconds=args.interval,
        max_iterations=args.iterations,
        use_async=args.use_async,
    )


if __name__ == "__main__":
    main()
