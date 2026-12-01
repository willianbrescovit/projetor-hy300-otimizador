# Controle do HY300 pelo celular

O app Controle HY300 Forttilo roda no projetor e entrega uma página na rede local. O celular usa Safari, Chrome ou outro navegador; não é necessário instalar APK no telefone. O Projectivy continua sendo a tela inicial.

![Controle no navegador do celular](imagens/controle-celular.png)

## Compatibilidade

A versão inicial aceita o fingerprint RK3326 documentado no README. Precisa que o firmware permita configurar propriedades do adbd (como ocorre no aparelho validado com SELinux permissivo) e de ADB interno sem exigência de chave RSA. Não instala root, não desativa autenticação RSA e não altera firmware. Se a preparação protegida falhar, os comandos ficam bloqueados e o motivo aparece no app.

## Instalar e abrir

1. Baixe **os dois APKs** nos Releases: `controle-servico-hy300.apk` e `controle-hy300.apk`. Ambos são para o projetor. O serviço fica sem ícone de abertura; o painel aparece como Controle HY300. A separação evita que a limpeza automática do firmware encerre o servidor quando você sai do painel.
2. Com ADB temporário já conectado conforme o guia principal, instale:

```bash
adb -s IP-DO-PROJETOR:5555 install --no-incremental -r controle-servico-hy300.apk
adb -s IP-DO-PROJETOR:5555 install --no-incremental -r controle-hy300.apk
adb -s IP-DO-PROJETOR:5555 shell am start -n br.com.forttilo.hy300.painel/.MainActivity
```

3. No projetor, escolha **Ligar controle e iniciar com o projetor**. O app agenda a recuperação automática do serviço. O firmware bloqueia o broadcast de boot de apps comuns; por isso um job persistente do Android verifica o serviço a cada 30 a 60 segundos. O controle pode levar cerca de um minuto adicional para responder após o sistema terminar de iniciar; a duração total do boot depende do aparelho.
4. Confira a mensagem de preparação e o endereço `http://IP-DO-PROJETOR:8080`.
5. Conecte o celular à mesma rede local, leia o QR ou digite o endereço no navegador. Não use rede de visitantes com isolamento entre aparelhos.
6. Digite o código de quatro números exibido no projetor. O navegador fica autorizado por um cookie local. Até dez sessões são guardadas; ao atingir o limite, um novo pareamento substitui as anteriores.
7. No navegador do celular, escolha **Adicionar à tela inicial** pelo menu ou pelo Compartilhar. O nome e a disponibilidade dessa opção dependem do navegador. Esse atalho não é um APK.
8. Volte ao Projectivy pelo controle físico. Não escolha o Controle HY300 como launcher: o manifesto dele nem oferece essa opção.

Para permitir a execução em segundo plano do serviço neste firmware, a configuração do aparelho de referência incluiu estes comandos específicos:

```bash
adb -s IP-DO-PROJETOR:5555 shell cmd deviceidle whitelist +br.com.forttilo.hy300.controle
adb -s IP-DO-PROJETOR:5555 shell cmd appops set br.com.forttilo.hy300.controle RUN_IN_BACKGROUND allow
adb -s IP-DO-PROJETOR:5555 shell cmd appops set br.com.forttilo.hy300.controle RUN_ANY_IN_BACKGROUND allow
```

Faça essa preparação antes de ativar o controle, enquanto o ADB temporário está acessível. Os demais aplicativos não são liberados. Essas permissões não removem o bloqueio de boot do fabricante: o job persistente continua necessário. Para atualizar uma instalação já ativa, abra primeiro o painel, desligue o controle e siga a reabertura temporária do ADB no guia principal. Depois de atualizar os dois APKs, abra o painel e ligue novamente.

O nome `projetor.local` usado no outro projeto não é anunciado por esta versão. Use o QR ou o IP mostrado no app. Se o roteador mudar o IP, abra o app novamente e recrie o atalho. Uma reserva DHCP no roteador pode manter o endereço, mas não é configurada automaticamente.

## O que o controle faz

- Setas e OK, Voltar, Início, Play/Pausa e volume.
- Área de gestos: deslizar equivale a uma seta; toque confirma. Não é um cursor livre.
- Digitação no campo que você já abriu no projetor. Até 300 caracteres ASCII; acentos, emojis e `%` não são enviados.
- Apagar uma letra, Enter e tecla Buscar.
- Captura **manual** da tela. Toque na imagem para clicar ou arraste para deslizar. A imagem não se atualiza sozinha.

Os botões são enviados por `input` do Android, então existe um atraso por comando. Não contém injetor permanente. No YouTube TV, Enter pode confirmar uma sugestão; use as setas e a tecla de pesquisa do próprio app quando necessário. Não foram copiadas as automações por coordenadas de outra versão do YouTube.

Netflix e outros conteúdos protegidos podem produzir captura preta. As setas e teclas continuam disponíveis, mas não há recriação automática da tela protegida. Esta versão não oferece espelhamento, Cast, AirPlay, receptor Chromecast ou controle de energia do projetor. Para ligar/desligar, use o controle físico.

## ADB e proteção da rede

O navegador fala HTTP na porta 8080 com o app. O app fala ADB por um socket Unix abstrato interno chamado `hy300_forttilo_adb` e encaminha uma lista fixa de ações. Não existe endpoint para executar shell livre.

Ao iniciar, configura `service.adb.listen_addrs=localabstract:hy300_forttilo_adb` e `service.adb.tcp.port=0`, e reinicia apenas adbd. O socket Unix é local ao aparelho; não é uma porta de rede. Não cria regras de firewall, não altera partições e não abre 5555 no roteador. Essas propriedades são temporárias; o inicializador agendado do app as reaplica quando o controle está habilitado.

Por isso o ADB do computador deixa de acessar a porta 5555 depois que o controle é ativado. O controle pelo celular usa 8080 e continua funcionando. A propriedade `service.adb.listen_addrs` é suportada no adbd daquele firmware; não se deve assumir suporte em todo HY300. Se a preparação falhar, a versão não tenta abrir TCP como alternativa.

A comunicação da página é HTTP local, sem criptografia TLS. O código de pareamento e o cookie não tornam uma rede pública confiável. Use somente rede própria. Não encaminhe 8080 ou 5555 para a internet.

Cinco códigos errados trocam o PIN e bloqueiam novas tentativas por 30 segundos. O PIN não é entregue pela página pública. Sessões usam token aleatório e cookie HttpOnly/SameSite. Origens web diferentes são recusadas. Ao atualizar, as sessões ficam guardadas; limpar dados ou desinstalar apaga as autorizações.

Ao desligar o serviço pelo botão do app, o servidor HTTP fecha e a inicialização automática é desabilitada e os dois IDs de jobs de recuperação são cancelados. O ADB interno pode permanecer ativo somente no socket Unix, sem porta TCP, até o reboot. Parar adbd manualmente interrompe os comandos. Desligue primeiro o controle no painel para que o inicializador também pare de tentar recuperá-lo.

## Como voltar atrás

Abra o app no projetor e escolha **Desligar controle**. Para invalidar somente os celulares, escolha **Esquecer celulares e trocar código**.

Para retirar apenas a exceção de segundo plano por ADB, quando não usar mais o serviço:

```bash
adb -s IP-DO-PROJETOR:5555 shell cmd deviceidle whitelist -br.com.forttilo.hy300.controle
adb -s IP-DO-PROJETOR:5555 shell cmd appops set br.com.forttilo.hy300.controle RUN_IN_BACKGROUND default
adb -s IP-DO-PROJETOR:5555 shell cmd appops set br.com.forttilo.hy300.controle RUN_ANY_IN_BACKGROUND default
```

Para remover de vez, desinstale **Controle HY300** e **Serviço Controle HY300** pelo menu de aplicativos e reinicie. As propriedades temporárias do adbd são descartadas ao reiniciar; o app desinstalado não as reaplica. Confira também Depuração USB/Internet Adb e os valores persistentes conforme o guia original, pois configurações anteriores do aparelho não são apagadas pela desinstalação.

Nada neste procedimento troca Projectivy, desinstala streaming, limpa suas contas ou regrava partições. Painel e serviço se comunicam por um provider protegido por uma permissão de assinatura; apps de outra assinatura não podem consultar o PIN nem ligar o serviço por esse canal. Ambos precisam da mesma chave. A chave de assinatura é privada e fica fora do GitHub. Builds próprias assinadas com outra chave não atualizam a instalação publicada sem antes desinstalar a versão anterior.

## Compilar e testar

Veja `controle-remoto/build.sh`. O build Linux usa JDK 17, Android SDK Platform 32, Build Tools 34.0.0 e ZXing Core 3.5.3 para gerar QR. A dependência é baixada no computador e validada por hash; o aparelho não baixa scripts nem bibliotecas.

```bash
export ANDROID_SDK_ROOT=/caminho/do/android-sdk
bash controle-remoto/build.sh
```

Sem uma chave definida, o script gera os dois APKs alinhados sem assinatura. Para assinar, defina `HY300_KEYSTORE`, `HY300_KEYSTORE_PASSWORD_FILE` e, se necessário, `HY300_KEY_ALIAS`. Preserve sua chave e sua senha fora do repositório.

O teste puro Java de `LocalAdbTest` usa um ADB simulado em loopback e não aciona um projetor. Testa handshake, mensagens, confirmação, recusa de AUTH e escape de aspas. A validação física inclui pareamento, teclas, captura, manutenção do Projectivy e inacessibilidade de 5555 pela rede. Consulte o registro de validação desta versão para o teste de reinicialização. Use o controle físico como alternativa durante a configuração.

O comando de desligar do painel também cancela os jobs 7101 e 7102. Não alteramos a propriedade global de otimização de memória do fabricante para fazer o controle funcionar.
