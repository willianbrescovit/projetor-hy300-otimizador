#!/usr/bin/env python3
"""Ajustes conservadores para o HY300 RK3326 validado. Padrão: diagnóstico."""
import argparse
import json
import re
import shlex
import subprocess
from pathlib import Path

FINGERPRINT = 'rockchip/rk3326_rgo/rk3326_rgo:11/RD2A.211001.002/eng.penggw.20251118.103857:userdebug/release-keys'
PACKAGES = ('com.google.android.adnoneu', 'com.fotas.wanapp',
            'com.xintu.systemadplayer', 'com.android.fungo', 'com.uv.droid.uota',
            'com.uv.droid.uotaback', 'android.rockchip.update.service', 'com.DeviceTest')
STATES = {0: 'default-state', 1: 'enable', 2: 'disable', 3: 'disable-user',
          4: 'disable-until-used'}


def package_state(dump):
    match = re.search(r'User 0:([^\n]*)', dump)
    if not match:
        raise ValueError('Estado do usuário 0 ausente')
    enabled = re.search(r'\benabled=(\d+)\b', match[1])
    installed = re.search(r'\binstalled=(true|false)\b', match[1])
    if not enabled or not installed or int(enabled[1]) not in STATES:
        raise ValueError('Estado do pacote não reconhecido')
    return {'enabled': int(enabled[1]), 'installed': installed[1] == 'true'}


class Device:
    def __init__(self, target):
        self.target = target

    def shell(self, *args):
        result = subprocess.run(['adb', '-s', self.target, 'shell', shlex.join(args)],
                                capture_output=True, text=True, timeout=60)
        if result.returncode:
            raise RuntimeError(result.stdout + result.stderr)
        return result.stdout.strip()

    def mutation(self, *args):
        output = self.shell(*args)
        if re.search(r'(^|\n)(Error:|Failure|Exception|Security exception)', output):
            raise RuntimeError(output)
        if output:
            print(output)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--alvo', required=True, help='Serial ADB ou IP:porta já conectado')
    modes = p.add_mutually_exclusive_group()
    modes.add_argument('--aplicar', action='store_true')
    modes.add_argument('--restaurar', action='store_true')
    p.add_argument('--backup', type=Path, default=Path('backup/hy300.json'))
    args = p.parse_args()
    device = Device(args.alvo)
    fingerprint = device.shell('getprop', 'ro.build.fingerprint')
    print('Firmware:', fingerprint)
    print(device.shell('df', '-h', '/data'))
    if not (args.aplicar or args.restaurar):
        print('Somente diagnóstico. Nenhuma alteração aplicada.')
        print('Perfil validado:', fingerprint == FINGERPRINT)
        return
    if fingerprint != FINGERPRINT:
        raise RuntimeError('Firmware diferente do validado; aplicação/restauração recusada.')
    if args.restaurar:
        state = json.loads(args.backup.read_text())
        if state.get('schema') != 1 or state.get('fingerprint') != fingerprint:
            raise RuntimeError('Backup incompatível.')
        # Confere o conteúdo inteiro antes de fazer a primeira alteração.
        for package, previous in state['packages'].items():
            if package not in PACKAGES or previous['enabled'] not in STATES:
                raise RuntimeError('Backup com pacote/estado desconhecido.')
        if set(state['settings']) != {'animator_duration_scale'}:
            raise RuntimeError('Backup com ajustes desconhecidos.')
        if state['wifi_verbose'] not in ('enabled', 'disabled'):
            raise RuntimeError('Backup com estado Wi-Fi desconhecido.')
        for package, previous in state['packages'].items():
            device.mutation('pm', STATES[previous['enabled']], '--user', '0', package)
        for key, value in state['settings'].items():
            if value is None:
                device.mutation('settings', 'delete', 'global', key)
            else:
                device.mutation('settings', 'put', 'global', key, value)
        device.mutation('cmd', 'wifi', 'set-verbose-logging', state['wifi_verbose'])
        print('Ajustes básicos restaurados; apps e dados pessoais preservados.')
        return
    if args.backup.exists():
        raise RuntimeError('Backup já existe. Preserve-o; escolha outro caminho para nova aplicação.')
    state = {'schema': 1, 'fingerprint': fingerprint, 'packages': {}, 'settings': {}}
    installed = set(device.shell('pm', 'list', 'packages', '--user', '0').splitlines())
    for package in PACKAGES:
        if 'package:' + package in installed:
            previous = package_state(device.shell('dumpsys', 'package', package))
            if previous['installed']:
                state['packages'][package] = previous
    value = device.shell('settings', 'get', 'global', 'animator_duration_scale')
    state['settings']['animator_duration_scale'] = None if value == 'null' else value
    wifi = device.shell('cmd', 'wifi', 'get-verbose-logging')
    match = re.search(r'\b(enabled|disabled)\b', wifi)
    if not match:
        raise RuntimeError('Estado anterior do Wi-Fi desconhecido; nenhuma alteração feita.')
    state['wifi_verbose'] = match[1]
    args.backup.parent.mkdir(parents=True, exist_ok=True)
    # Criação exclusiva: nunca sobrescreve o estado original.
    with args.backup.open('x') as f:
        json.dump(state, f, indent=2, ensure_ascii=False)
    args.backup.chmod(0o600)
    print('Backup salvo:', args.backup)
    for package in state['packages']:
        device.mutation('pm', 'disable-user', '--user', '0', package)
    device.mutation('settings', 'put', 'global', 'animator_duration_scale', '0')
    device.mutation('cmd', 'wifi', 'set-verbose-logging', 'disabled')
    print('Concluído. Faça a validação do guia antes de encerrar o acesso.')


if __name__ == '__main__':
    try:
        main()
    except (OSError, ValueError, KeyError, RuntimeError, subprocess.SubprocessError) as error:
        raise SystemExit('Interrompido: ' + str(error))
