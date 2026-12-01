# Origem e dependências

O controle independente foi escrito para o HY300 RK3326 a pedido de Willian. O ZIP privado “Projetor HY300” foi consultado para entender a experiência de controle por navegador. Não foram importados o launcher Início, suas classes, automações de motor/Chromecast, imagens, firmware, chaves de assinatura ou dados pessoais daquele arquivo.

Código próprio sob a licença MIT da raiz deste repositório.

O QR code usa ZXing Core 3.5.3, de ZXing Authors, sob Apache License 2.0. Projeto: https://github.com/zxing/zxing . A dependência é obtida no build, com SHA-256 fixado; não há download de código no projetor nem no navegador do celular. A licença e os avisos da dependência devem acompanhar a distribuição.

O protocolo ADB é descrito no código do Android Open Source Project: https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/main/protocol.txt . No Android, o cliente usa somente um socket Unix abstrato local e recusa AUTH; não instala root e não desativa autenticação ADB do firmware.
