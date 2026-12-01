# Otimizador e guia do projetor HY300 RK3326

Adaptação documentada para um HY300 com Rockchip RK3326 e Android 11. Mantém o firmware original, usa Projectivy como tela inicial e reduz tarefas desnecessárias. Não instala um Android novo.

**Comece pelo [guia completo](docs/GUIA-HY300.md)** ou baixe o [PDF](docs/Guia-HY300.pdf).

## Controle pelo celular

Agora há um controle independente que mantém o Projectivy. Instale os dois APKs **no projetor**: o serviço e o painel. No Android ou iPhone, abra o QR/endereço no navegador, digite o código mostrado na projeção e adicione à tela inicial. Não precisa instalar APK no celular.

- [Como instalar e usar o controle](docs/CONTROLE-REMOTO.md)
- [Baixar os APKs](https://github.com/willianbrescovit/projetor-hy300-otimizador/releases/tag/v0.2.0)
- [Código do controle](controle-remoto/)
- [Registro de validação](docs/VALIDACAO-CONTROLE.md)

O serviço usa um socket Unix interno do Android; a porta ADB 5555 não fica aberta na rede. A página usa HTTP local na porta 8080, com pareamento. A separação em dois APKs contorna o encerramento forçado de apps ao sair de uma tela neste firmware.

## Compatibilidade

Validado em **um aparelho**, com 1 GB de RAM, 8 GB anunciados e este firmware:

```
rockchip/rk3326_rgo/rk3326_rgo:11/RD2A.211001.002/eng.penggw.20251118.103857:userdebug/release-keys
```

O nome HY300 é usado em placas diferentes. O script recusa alterações em outro fingerprint; o modo de diagnóstico pode ser usado para identificar outro aparelho. Não execute o otimizador HY320 Allwinner neste Rockchip.

## Uso rápido

Instale Python 3 e ADB no computador. Primeiro habilite o acesso seguindo o guia. Troque o IP de exemplo pelo IP do seu projetor.

```bash
adb connect 192.168.1.50:5555
python3 otimizar.py --alvo 192.168.1.50:5555
python3 otimizar.py --alvo 192.168.1.50:5555 --aplicar
```

O padrão é somente diagnóstico. `--aplicar` salva `backup/hy300.json` antes das alterações, desativa até oito pacotes presentes, desliga o log detalhado do Wi-Fi e reduz a animação restante. Não regrave nem descarte esse backup.

```bash
python3 otimizar.py --alvo 192.168.1.50:5555 --restaurar
```

A restauração deste script cobre **somente os ajustes básicos que ele aplicou**. Launcher, Netflix, DNS, Bluetooth, compilação, FOTA e limpeza de logs são procedimentos separados, explicados no guia.

## Resultado registrado no aparelho de referência

- Armazenamento disponível passou de 362 MiB antes da limpeza dos logs para 2540 MiB ao final.
- 75 comandos de compilação terminaram com sucesso na sessão original.
- Projectivy 4.73 abriu após reiniciar; YouTube abriu; Netflix instalada pela Play Store chegou à tela de entrada.
- Reprodução com conta Netflix, áudio e HDMI não foram validados fisicamente nessa sessão.
- ADB e SSH temporários foram encerrados ao final.

Esses números descrevem aquela sessão, não uma promessa para todo HY300. Não medimos porcentagem de ganho de velocidade. O script publicado agora foi validado com testes simulados; não foi reaplicado no projetor para preparar esta publicação.

## Arquivos

- `docs/GUIA-HY300.md`: explicação e passo a passo completo.
- `docs/Guia-HY300.pdf`: versão para baixar e ler fora do GitHub.
- `otimizar.py`: diagnóstico, aplicação básica e restauração do próprio backup.
- `tests/test_otimizar.py`: verificações com ADB simulado, sem aparelho real.

Distribuímos apenas os APKs próprios do controle. Não distribuímos APKs de terceiros, credenciais, backups privados, firmware ou ferramentas para remover recursos premium. Não foi instalado receptor Chromecast/AirPlay no aparelho de referência.

O PDF Forttilo enviado pelo autor foi preservado. Para a correção do acesso via Termux e para o controle novo, consulte os guias Markdown atualizados.

## Créditos

Inspirado no [projeto HY320 Mini de cavaleiro-ai](https://github.com/cavaleiro-ai/projetor-hy320-mini-otimizador). Este repositório é separado e não altera o suporte Allwinner do original. O script e a documentação HY300 foram preparados a partir da sessão de configuração do aparelho de Willian. Projectivy, Termux, YouTube e Netflix pertencem aos respectivos autores.

Código e documentação próprios sob licença MIT. Apps de terceiros seguem suas próprias licenças.
