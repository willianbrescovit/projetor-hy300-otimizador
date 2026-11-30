"""ADB simulado para validar backup, recusa e restauração sem aparelho."""
import importlib.util
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

spec = importlib.util.spec_from_file_location('otimizar', Path(__file__).parents[1] / 'otimizar.py')
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)


class FakeDevice:
    fingerprint = m.FINGERPRINT
    calls = []
    fail_mutation = False

    def __init__(self, target):
        self.target = target

    def shell(self, *args):
        if args == ('getprop', 'ro.build.fingerprint'):
            return self.fingerprint
        if args[0] == 'df':
            return 'data 3.5G'
        if args[:3] == ('pm', 'list', 'packages'):
            return 'package:' + m.PACKAGES[0]
        if args[0] == 'dumpsys':
            return 'User 0: installed=true hidden=false enabled=0 stopped=false'
        if args[0] == 'settings':
            return 'null'
        if args[:2] == ('cmd', 'wifi'):
            return 'Wi-Fi verbose logging is enabled'
        raise AssertionError(args)

    def mutation(self, *args):
        self.calls.append(args)
        if self.fail_mutation:
            raise RuntimeError('Falha ADB simulada')


class SafetyTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.backup = Path(self.tmp.name) / 'state.json'
        FakeDevice.fingerprint = m.FINGERPRINT
        FakeDevice.calls = []
        FakeDevice.fail_mutation = False

    def tearDown(self):
        self.tmp.cleanup()

    def run_main(self, *options):
        with patch.object(m, 'Device', FakeDevice), patch('sys.argv', ['otimizar.py', '--alvo', 'simulado', '--backup', str(self.backup), *options]):
            m.main()

    def test_diagnostic_never_changes_device_or_writes_backup(self):
        self.run_main()
        self.assertEqual(FakeDevice.calls, [])
        self.assertFalse(self.backup.exists())

    def test_wrong_firmware_refused_before_changes(self):
        FakeDevice.fingerprint = 'outro-firmware'
        with self.assertRaisesRegex(RuntimeError, 'Firmware diferente'):
            self.run_main('--aplicar')
        self.assertEqual(FakeDevice.calls, [])
        self.assertFalse(self.backup.exists())

    def test_backup_kept_if_first_change_fails(self):
        FakeDevice.fail_mutation = True
        with self.assertRaisesRegex(RuntimeError, 'Falha ADB'):
            self.run_main('--aplicar')
        state = json.loads(self.backup.read_text())
        self.assertEqual(state['packages'][m.PACKAGES[0]]['enabled'], 0)
        self.assertIsNone(state['settings']['animator_duration_scale'])
        self.assertEqual(state['wifi_verbose'], 'enabled')

    def test_reapply_does_not_overwrite_original(self):
        self.run_main('--aplicar')
        original = self.backup.read_bytes()
        FakeDevice.calls = []
        with self.assertRaisesRegex(RuntimeError, 'Backup já existe'):
            self.run_main('--aplicar')
        self.assertEqual(self.backup.read_bytes(), original)
        self.assertEqual(FakeDevice.calls, [])

    def test_restore_null_means_delete_and_default_state_preserved(self):
        self.run_main('--aplicar')
        FakeDevice.calls = []
        self.run_main('--restaurar')
        self.assertIn(('pm', 'default-state', '--user', '0', m.PACKAGES[0]), FakeDevice.calls)
        self.assertIn(('settings', 'delete', 'global', 'animator_duration_scale'), FakeDevice.calls)
        self.assertIn(('cmd', 'wifi', 'set-verbose-logging', 'enabled'), FakeDevice.calls)
        self.assertFalse(any('uninstall' in c for c in FakeDevice.calls))

    def test_unknown_package_in_backup_refused(self):
        self.run_main('--aplicar')
        state = json.loads(self.backup.read_text())
        state['packages']['com.android.systemui'] = {'enabled': 0}
        self.backup.write_text(json.dumps(state))
        FakeDevice.calls = []
        with self.assertRaisesRegex(RuntimeError, 'desconhecido'):
            self.run_main('--restaurar')
        self.assertEqual(FakeDevice.calls, [])

    def test_unrecognized_package_dump_refused(self):
        with self.assertRaises(ValueError):
            m.package_state('User 10: installed=true enabled=0')


if __name__ == '__main__':
    unittest.main()
