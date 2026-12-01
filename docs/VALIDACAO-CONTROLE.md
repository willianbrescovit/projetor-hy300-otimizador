# Validação do controle versão 0.2.0

Validado em 1 de dezembro de 2026 no HY300 RK3326 Android 11 identificado no README. APKs com versionCode 4. Os dois componentes foram assinados pela mesma chave; o certificado público SHA-256 é `c399ef1d5fae64abb1a119e46476d15af3d313197e65d1fbff462d0063ba6fa1`.

## Conferido no aparelho

- Instalação do serviço e do painel sem substituir o Projectivy.
- Pareamento com PIN de quatro dígitos e preservação da autorização após reiniciar.
- Botões Início, Voltar e OK; navegação por toque na imagem.
- Digitação ASCII e Enter em um terminal controlado para configuração.
- Comandos de volume registrados pelo AudioService; teste de diminuir e aumentar.
- Captura de tela real pelo socket Unix interno do adbd.
- Requisição de comando sem cookie recusada com HTTP 401.
- Requisição de outra origem web recusada com HTTP 403.
- Tecla fora da lista permitida recusada com HTTP 400.
- Painel fechado com Voltar e Projectivy restaurado, mantendo o servidor ativo.
- Porta TCP 5555 sem listener; adbd restrito ao socket Unix abstrato local.
- Inicialização por job persistente: controle respondeu cerca de 50 segundos após o reboot de teste, sem abrir Termux ou o painel.

## Conferido no computador

- Compilação dos dois APKs e validação das assinaturas v2/v3.
- Build público sem assinatura executado com JDK 17, Platform 32 e Build Tools 34.0.0.
- Teste Java de protocolo com handshake, confirmação, resposta, recusa de AUTH e escape de aspas.
- Sete testes existentes do otimizador Python continuaram passando.
- Página real em Chromium com viewport móvel 390x844 e 375x667, sem rolagem horizontal.
- Pareamento, botão Voltar e carregamento da imagem real acionados pela página em teste automatizado.
- Página final carregada novamente após reboot com a sessão anterior.

## Particularidades encontradas e tratadas

O firmware força o encerramento do pacote que sai da tela. Por isso o painel e o serviço usam pacotes distintos, com comunicação protegida por assinatura.

O firmware também impede iniciar processos de apps comuns por broadcast, inclusive BOOT_COMPLETED. A exceção de bateria sozinha não resolve. O serviço usa um job persistente do JobScheduler, que não depende desse broadcast para ser recuperado após reiniciar. Não alteramos o framework nem a propriedade global de otimização de memória.

O su do firmware é acessível ao usuário shell do ADB, mas não ao usuário do Termux. O controle não precisa executar su diretamente: este firmware permite configurar o adbd local com setprop. A comunicação de produção usa socket Unix, não TCP.

## Limites da validação

Não houve teste físico com Safari/iPhone nem com todos os modelos de celular. Os tamanhos móveis foram emulados no Chromium. Não foram testados todos os apps de streaming ou campos de senha. Conteúdo protegido pode gerar tela preta. Não há suporte a acentos/emojis na digitação, cursor livre, Cast ou ligar/desligar o projetor.

A validação vale para um aparelho e firmware. O script de preparação básico e o controle recusam aplicar seu perfil em firmware diferente. Não é uma garantia de compatibilidade com qualquer produto vendido como HY300.
