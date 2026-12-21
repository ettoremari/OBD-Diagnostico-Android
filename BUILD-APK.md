# Gerar e instalar o APK

O workflow `.github/workflows/android-apk.yml` compila o aplicativo com JDK 17, Android SDK 35 e Gradle 8.9 sempre que houver push na branch `feature/android-foundation`, ou manualmente pela aba Actions.

## Saída

O workflow publica `app-debug.apk` e seu checksum SHA-256 em uma GitHub Release. O APK é de depuração e não deve ser tratado como uma versão assinada para distribuição comercial.

## Instalação e validação física

1. Baixe `app-debug.apk` na Release.
2. No Android, autorize a instalação do aplicativo de origem usada para baixar o arquivo.
3. Instale e conceda a permissão Bluetooth solicitada.
4. Pareie previamente o ELM327 nas configurações Bluetooth do Android.
5. No aplicativo, atualize os dispositivos pareados, selecione o adaptador e conecte.
6. Teste primeiro a leitura de sensores e depois a consulta de DTCs.

A validação real da comunicação exige um adaptador ELM327 físico e um veículo compatível; a compilação automatizada não substitui esse teste.
