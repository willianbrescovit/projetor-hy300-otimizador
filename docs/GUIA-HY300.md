# Guia de configuração e otimização do HY300

Este guia explica o que fizemos, por que fizemos e como repetir a configuração em um HY300 Rockchip RK3326 com Android 11. A preparação ocorreu em novembro de 2026; a publicação foi organizada em 30 de novembro de 2026. O objetivo é melhorar a navegação e recuperar espaço mantendo o Android e os controles próprios do projetor.

A tela inicial passou a ser o Projectivy, mas o Android original continua por baixo. O launcher muda a apresentação; desativar pacotes, reduzir logs e compilar apps são ajustes separados que afetam o funcionamento do sistema. Não gravamos firmware e não instalamos root: o firmware daquele aparelho já oferecia acesso administrativo.

## 1 Compatibilidade e resultado

Aparelho de referência: HY300, RK3326, Android 11, 1 GB de RAM e 8 GB anunciados. A partição de dados utilizável tinha aproximadamente 3,5 GB. A propriedade ro.hardware retornou rk30board e ro.board.platform retornou rk3326.

Fingerprint validado pelo script:

```
rockchip/rk3326_rgo/rk3326_rgo:11/RD2A.211001.002/eng.penggw.20251118.103857:userdebug/release-keys
```

O HY320 Mini do projeto que inspirou esta adaptação usa Allwinner H713. Os nomes de pacotes, propriedades e serviços diferem. Não rode o script HY320 diretamente no HY300 Rockchip. Mesmo entre HY300, confira a placa e o firmware antes de mexer.

No aparelho de referência, o espaço disponível passou de 362 MiB antes da limpeza de logs para 2540 MiB ao final. Houve 75 comandos de compilação concluídos. Projectivy, DNS e pacotes desativados foram conferidos após reiniciar. Não medimos uma porcentagem de melhora de velocidade. Esses resultados dependem do firmware e do estado inicial.

## 2 O que você precisa

Um computador com Python 3 e ADB, o controle do projetor e os dois aparelhos na mesma rede local. Um teclado USB no projetor facilita muito a digitação. Os comandos deste guia usam o terminal do Linux ou Zorin; no Windows use Python e os Platform Tools oficiais, ajustando python3 para python quando necessário.

No Zorin ou Ubuntu:

```bash
sudo apt update
sudo apt install adb python3 openssh-client
adb version
python3 --version
```

No PDF, uma barra invertida no fim de um comando indica continuação na próxima linha; copie também a linha seguinte. No guia do GitHub, os comandos estão inteiros.

Baixe este repositório pelo botão Code e Download ZIP no GitHub, extraia e abra um terminal dentro da pasta. O IP 192.168.1.50 é apenas exemplo: substitua pelo endereço atual do projetor. O IP pode mudar após reiniciar; consulte novamente quando uma conexão parar.

## 3 Habilitar a depuração e descobrir o IP

Abra Configurações, Sobre e Número da versão. Pressione OK repetidamente, normalmente sete vezes, até liberar as opções do desenvolvedor. Na tela do aparelho testado, Versão abria uma tela verde e Versão do kernel abria testes; o campo correto era Número da versão.

Volte às configurações e procure Opções do desenvolvedor. Ative Depuração USB e, se existir, Internet Adb. Confira o IP em Rede, Wi-Fi, detalhes da rede conectada ou Sobre e Status. Os nomes exatos podem mudar conforme o firmware.

No computador:

```bash
adb connect 192.168.1.50:5555
adb devices
```

Se aparecer uma autorização no projetor, aceite apenas a conexão do seu computador. O estado esperado em adb devices é device. Em unauthorized, aceite a autorização; em offline, reconecte. Em conexão recusada ou timeout, não suponha que o script de otimização irá resolver o acesso.

No nosso firmware, a opção Internet Adb não habilitava a porta: o trecho de ativação no arquivo init do fabricante estava comentado. A porta USB também estava configurada como host. Por isso, um cabo USB-A para USB-C com dados não bastou. Não alteramos esse arquivo nem o modo da controladora USB.

## 4 Alternativa de acesso usando Termux

Use esta alternativa somente se o caminho ADB comum falhar. Instale Termux a partir de uma origem oficial listada pelo projeto. Não misture o app e seus complementos de origens diferentes. O APK deve ser compatível com a versão Android e com a arquitetura do aparelho. Termux não concede root por conta própria.

No Termux do projetor:

```bash
pkg update
pkg install openssh
whoami
passwd
sshd
```

Anote o usuário exibido por whoami e defina uma senha própria. No computador, substitua USUARIO e IP pelos valores reais:

```bash
ssh -p 8022 USUARIO@192.168.1.50
```

A senha é digitada sem aparecer na tela. Também é possível cadastrar uma chave pública SSH para não digitar a senha a cada acesso; nunca copie sua chave privada para o projetor ou para o GitHub. Não abra portas no roteador e não desative o firewall do computador para fazer isso funcionar.

Já conectado ao Termux, use o setprop do Android para abrir o ADB temporário no firmware validado:

```bash
/system/bin/setprop service.adb.listen_addrs ''
/system/bin/setprop service.adb.tcp.port 5555
/system/bin/setprop ctl.restart adbd
```

Depois volte ao terminal do computador e rode adb connect. Este firmware com SELinux permissivo aceitou esses comandos sem root no Termux. A permissão precisa ser verificada em outros aparelhos; não instale root para contorná-la.

Correção confirmada em 1 de dezembro de 2026: `/system/xbin/su` é executável pelo usuário shell do ADB, mas não pelo usuário comum do Termux. Se você vir Permission denied no Termux, isso não indica que digitou a senha errada. Quando necessário, o acesso administrativo das etapas avançadas é feito por `adb shell su 0`, depois de estabelecer o ADB.

Se você instalar o Controle HY300, ele troca o ADB TCP por um socket Unix interno. Isso protege a porta administrativa de rede; veja [o guia do controle](CONTROLE-REMOTO.md). Não reabra TCP enquanto estiver apenas usando o controle pelo celular.

## 5 Conferir o aparelho e guardar o estado

No computador, use o serial IP:porta em todos os comandos para não atingir outro aparelho conectado. Os comandos abaixo confirmam a identidade:

```bash
adb -s 192.168.1.50:5555 shell getprop ro.board.platform
adb -s 192.168.1.50:5555 shell getprop ro.hardware
adb -s 192.168.1.50:5555 shell getprop ro.build.fingerprint
python3 otimizar.py --alvo 192.168.1.50:5555
```

O último comando só diagnostica. O script publicado aceita alterações apenas no fingerprint validado; ele não tem opção para ignorar essa verificação. Outro firmware exige uma nova análise, não apenas mudar o nome do modelo no arquivo.

Antes de procedimentos manuais, crie uma pasta backup e guarde os estados necessários. Por exemplo:

```bash
mkdir -p backup
adb -s 192.168.1.50:5555 shell settings list global > backup/global.txt
adb -s 192.168.1.50:5555 shell pm list packages -d > backup/desativados.txt
adb -s 192.168.1.50:5555 shell df -h /data > backup/espaco.txt
adb -s 192.168.1.50:5555 shell dumpsys package > backup/pacotes.txt
```

Esses arquivos podem conter identificadores e configurações pessoais. Guarde localmente e não publique. O backup de configurações não é uma imagem completa de recuperação do aparelho.

## 6 Aplicar os ajustes básicos

```bash
python3 otimizar.py --alvo 192.168.1.50:5555 --aplicar
```

O script salva backup/hy300.json antes de mudar qualquer ajuste. Se já existir, ele interrompe para preservar o estado anterior. Se ocorrer uma falha durante a aplicação, alguns ajustes podem já ter sido feitos: conserve o backup e use a restauração antes de repetir.

Ele desativa apenas os pacotes desta lista que existirem para o usuário 0:

- com.google.android.adnoneu
- com.fotas.wanapp
- com.xintu.systemadplayer
- com.android.fungo
- com.uv.droid.uota
- com.uv.droid.uotaback
- android.rockchip.update.service
- com.DeviceTest

São componentes selecionados durante a análise do firmware de referência, ligados a publicidade, funções auxiliares, atualização e teste de fábrica. Desativar os atualizadores também impede suas tarefas automáticas. Não remova em massa tudo que tenha nome parecido em outro firmware.

O script também define animator_duration_scale como 0 e desliga o registro detalhado do Wi-Fi. No aparelho original, as outras duas escalas de animação já estavam em 0; por isso não são alteradas. Não mexe no controle de projeção, correção trapezoidal, sensores, controle remoto, serviços Google, Play Store ou launcher antigo.

Para desfazer apenas os ajustes aplicados por este script:

```bash
python3 otimizar.py --alvo 192.168.1.50:5555 --restaurar
```

Use o mesmo backup e firmware. Aplicativos instalados, suas contas e seus dados são preservados. Essa restauração não desfaz os procedimentos opcionais seguintes.

## 7 Instalar e configurar o Projectivy

Na sessão original instalamos Projectivy Launcher 4.73 pelo APK oficial do desenvolvedor. Use a Play Store, se disponível, ou os releases do projeto spocky/miproja1. Evite APK modificado. A versão 4.73 é a referência histórica, não uma afirmação de versão mais recente.

No Linux, depois de baixar o arquivo oficial:

```bash
sha256sum ProjectivyLauncher-4.73.apk
adb -s 192.168.1.50:5555 install -r ProjectivyLauncher-4.73.apk
```

O SHA-256 do arquivo usado naquela sessão foi:

```
74e33af1e5e13831a69a0669d2b68b02150bf9df1ae1df437dc67e3f8d52c790
```

Esse hash identifica somente aquele arquivo, não qualquer versão do launcher. Abra o Projectivy, conclua a introdução e escolha-o como app de início. Para a versão de referência, também usamos:

```bash
adb -s 192.168.1.50:5555 shell cmd package set-home-activity com.spocky.projengmenu/.ui.home.MainActivity
```

Mantivemos o launcher original instalado para retorno. No Projectivy, desativamos a troca automática de papel de parede, ativamos Favoritos e colocamos YouTube e Netflix no topo. Não concedemos acesso a notificações e recusamos telemetria na introdução. Os nomes das opções variam por versão.

Os recursos premium do Projectivy continuam pertencendo ao desenvolvedor. Não removemos bloqueios de pagamento. Também não instalamos um receptor Chromecast ou AirPlay; esse recurso foi discutido e ficou para depois.

## 8 YouTube Netflix e transmissão do celular

O YouTube TV 3.05.003 já estava instalado; foi mantido e aberto para conferência. Na Netflix, instalamos pela Play Store a versão disponível naquela sessão, 9.92.0 build 9 74772. Ela chegou à tela com o botão Entrar.

Faça login com sua própria conta e teste vídeo, áudio, navegação e controle remoto. A abertura da tela de entrada não garante reprodução, resolução HD ou certificação de DRM. A reprodução com conta Netflix não foi testada na sessão original. Não copie APKs de Netflix de fontes desconhecidas e não publique instaladores proprietários no repositório.

Um app receptor de transmissão é uma instalação adicional. Ele não transforma automaticamente o HY300 em um Chromecast certificado e pode ter anúncios, limitações ou assinatura. O resultado documentado aqui não inclui esse receptor.

## 9 Ajustes opcionais e como desfazer

Antes de cada ajuste, anote seu valor anterior. Se settings get retornar null, a restauração correspondente é settings delete; se retornar um valor, use settings put com esse valor.

DNS privado: usamos um serviço de terceiros para filtrar parte dos anúncios e rastreadores. É opcional, pode bloquear algo necessário e não remove anúncios de vídeo do YouTube. O operador do DNS passa a processar as consultas do aparelho. Registre antes private_dns_mode e private_dns_specifier.

```bash
adb -s 192.168.1.50:5555 shell settings put global private_dns_mode hostname
adb -s 192.168.1.50:5555 shell settings put global private_dns_specifier x-hagezi-proplus.freedns.controld.com
```

Se a rede falhar e os dois valores originais eram null, remova-os:

```bash
adb -s 192.168.1.50:5555 shell settings delete global private_dns_mode
adb -s 192.168.1.50:5555 shell settings delete global private_dns_specifier
```

Bluetooth: desligamos porque não havia dispositivo pareado em uso. Use Configurações para desligar e religar. Não faça isso se o controle, uma caixa de som ou outro acessório depender de Bluetooth.

Relógio: na sessão original usamos data e hora automáticas e ntp_server 216.239.35.0. Só ajuste isso se a hora estiver incorreta; anote e restaure os valores anteriores. Hora errada pode atrapalhar acesso aos serviços.

Compilação: houve 75 comandos bem-sucedidos no aparelho de referência. A maioria usou speed; YouTube, Netflix e serviços Google usaram speed-profile. Chrome e Play Store ficaram fora. Não copie o número 75 como meta e não compile todos os pacotes sem considerar o espaço disponível.

Exemplo opcional para um app presente, depois de recuperar espaço:

```bash
adb -s 192.168.1.50:5555 shell cmd package compile -m speed-profile -f com.google.android.youtube.tv
```

Para devolver a gestão da compilação desse app ao Android:

```bash
adb -s 192.168.1.50:5555 shell cmd package compile --reset com.google.android.youtube.tv
```

O reset não recupera os arquivos compilados antigos byte a byte. A compilação pode levar minutos e não resolve limitação de RAM ou certificação de streaming.

## 10 Limpeza avançada que liberou espaço

A principal recuperação de espaço veio de arquivos em /data/vendor/logs. Na sessão original, eles ocupavam cerca de 2,5 GB alocados apesar de terem aproximadamente 9,9 MB de conteúdo lógico. Copiamos os arquivos, validamos seus hashes e limpamos somente os logs identificados. O coletor ABC foi desativado com persist.abc_switch=0 e permaneceu parado após reiniciar.

Esta etapa exige análise e acesso administrativo preexistente. O script público não apaga esse diretório. Não use rm -rf /data nem limpe /data/vendor inteiro. Também não apagamos /data/per_boot/zram_swap, dados de Wi-Fi, DRM, contas ou arquivos pessoais.

Para investigar no computador:

```bash
adb -s 192.168.1.50:5555 shell su 0 id
adb -s 192.168.1.50:5555 shell su 0 du -k /data/vendor/logs
adb -s 192.168.1.50:5555 shell getprop persist.abc_switch
adb -s 192.168.1.50:5555 shell su 0 ls -laR /data/vendor/logs
```

Guarde o valor anterior de persist.abc_switch. No Linux, copie uma imagem tar somente desse diretório para o computador, sem criar mais um arquivo grande na memória do projetor:

```bash
adb -s 192.168.1.50:5555 exec-out su 0 tar -C /data/vendor -cf - logs > backup/logs-vendor.tar
tar -tf backup/logs-vendor.tar
```

O arquivo tar listado não basta como prova: extraia em uma pasta local, compare o SHA-256 de cada arquivo com a saída de sha256sum do mesmo arquivo no projetor e preserve a lista dos caminhos. Use aspas em nomes com espaços. Só depois da cópia confirmada e de identificar o processo responsável, pare a coleta:

```bash
adb -s 192.168.1.50:5555 shell su 0 setprop persist.abc_switch 0
```

O estado original local deve orientar o retorno: não suponha que o valor anterior era 1. No registro final do aparelho de referência, o valor guardado para restauração era 0. Apague, se realmente necessário, somente cada arquivo de log previamente identificado e copiado. Não há comando genérico de exclusão neste guia porque os caminhos e a função de cada arquivo precisam ser conferidos no aparelho.

Depois compare df -h /data e observe se os logs voltam a crescer após reiniciar. Caches são recriados; o espaço alocado anterior não precisa nem deve ser reproduzido para desfazer o ajuste. Se você precisar devolver um log, preserve o conteúdo, caminho, proprietário, permissões e contexto de segurança originais. Isso não equivale a restaurar firmware.

## 11 Tratamento específico do FOTA

O pacote com.adups.fota continuava persistente no firmware de referência mesmo após ser desativado. Fizemos remoção somente para o usuário 0 com preservação dos dados; o APK de sistema não foi apagado. Esta etapa é separada e não está no script básico:

```bash
adb -s 192.168.1.50:5555 shell pm uninstall -k --user 0 com.adups.fota
```

Antes disso, registre o estado enabled do pacote e confirme que ele é um app de sistema disponível para restauração. A remoção desliga a função de atualização desse componente. Para disponibilizá-lo novamente:

```bash
adb -s 192.168.1.50:5555 shell cmd package install-existing --user 0 com.adups.fota
```

Depois devolva o estado enabled anterior. Se era 0, use pm default-state --user 0 com.adups.fota; se era 1, use pm enable. Não transforme essa lista em um procedimento de remoção de apps de sistema indiscriminado.

## 12 Validar reiniciar e encerrar o acesso

Confira espaço, pacotes e o app de início. Reinicie somente depois de terminar os comandos e de salvar os backups:

```bash
adb -s 192.168.1.50:5555 shell df -h /data
adb -s 192.168.1.50:5555 shell pm list packages -d
adb -s 192.168.1.50:5555 shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb -s 192.168.1.50:5555 reboot
```

Depois confira no controle se o Projectivy abriu, se Wi-Fi e YouTube funcionam e se Netflix reproduz com sua conta. Teste também foco, correção trapezoidal, áudio e HDMI. As portas temporárias podem fechar no reboot; isso é esperado. Consulte o IP de novo antes de reconectar.

Ao terminar, desligue Internet Adb e Depuração USB pelas configurações. Se abriu o ADB por su, encerre-o pelo Termux ou SSH:

```bash
/system/bin/setprop service.adb.tcp.port 0
/system/bin/setprop ctl.restart adbd
pkill sshd
```

Execute pkill sshd por último: ele fecha a própria sessão SSH. Não deixe persist.adb.tcp.port em 5555. Na sessão original seu valor foi temporariamente alterado para testar o reboot e depois devolvido ao valor anterior vazio. Apenas adb disconnect no computador não fecha a porta do projetor.

Para voltar ao launcher original, use Configurações e Apps padrão. No firmware de referência, o componente registrado era:

```
com.chiptrip.tv.launcher/com.dymt.tvlauncher.activity.HomeActivity
```

A restauração básica não desinstala Projectivy ou Netflix. Se quiser removê-los, primeiro devolva o launcher original e desinstale pelos menus, sabendo que isso pode apagar dados e logins dos apps. O script restaurar.py que ficou na pasta privada da sessão usa o estado daquela configuração completa; ele não é o mesmo script público otimizar.py e não foi publicado com backups pessoais.

## 13 Problemas comuns e limites

ADB não conecta: confira o IP, mesma rede, autorização e se adbd escuta a porta. Internet Adb ligado na tela não garantia isso no firmware testado. USB com dados não garante modo dispositivo na porta do projetor.

Termux não instala: confira origem oficial, compatibilidade do APK, espaço livre e conflito de assinatura com uma instalação anterior. Não apague dados sem cópia. Um teclado USB ajuda na configuração; depois do SSH, a maior parte da digitação ocorre no computador.

Tela inicial estranha: volte ao launcher original ainda instalado ou escolha novamente o app de início. Se perdeu a rede após DNS privado, restaure seus valores anteriores.

Netflix não reproduz ou fica limitada: instalação e abertura não comprovam DRM, resolução ou certificação. Teste sua conta; não há ajuste neste projeto que prometa transformar o HY300 em aparelho certificado.

Android limpo: não instalamos. A placa precisa de drivers próprios para vídeo, projeção, Wi-Fi e controles; uma imagem de outro HY300 ou HY320 não é um substituto seguro. Esta publicação não contém firmware para flash.

## 14 Fontes e créditos

Projeto que motivou a adaptação: https://github.com/cavaleiro-ai/projetor-hy320-mini-otimizador

ADB oficial: https://developer.android.com/tools/adb

Termux e origens de instalação: https://github.com/termux/termux-app#installation

Projectivy e releases oficiais: https://github.com/spocky/miproja1/releases

Versão histórica utilizada: https://github.com/spocky/miproja1/releases/tag/4.73

DNS opcional e listas HaGeZi: https://github.com/hagezi/dns-blocklists

As medições, nomes de pacotes, particularidades do firmware e escolhas relatadas vêm dos registros locais da sessão HY300. Os backups privados, chaves, redes salvas e contas não fazem parte deste repositório.
