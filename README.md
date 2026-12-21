# OBD Diagnóstico Professional

Aplicativo Android nativo para diagnóstico automotivo via adaptadores ELM327.

## Estado atual — fundação v0.1.0

Implementado nesta branch:
- Projeto Android Kotlin + Jetpack Compose.
- Conexão Bluetooth Classic SPP com dispositivos previamente pareados.
- Inicialização básica do ELM327 (ATZ, ATE0, ATL0, ATS0, ATH0, ATSP0).
- Leitura manual de PIDs genéricos: RPM, velocidade, temperatura do líquido, temperatura do ar, MAP, posição da borboleta e carga calculada.
- Consulta somente leitura de DTCs armazenados (Mode 03).
- Interpretador compatível com respostas ELM compactadas (ATS0).

## Próximas etapas
1. Validar build e conexão em adaptadores reais.
2. Implementar varredura de PIDs suportados (Mode 01 PID 00 e páginas seguintes).
3. Monitoramento contínuo com controle de frequência e gráficos.
4. DTC pendentes/permanentes e dados freeze-frame.
5. Bluetooth Low Energy (BLE), além do Bluetooth Classic atual.
6. Persistência local de sessões e relatórios.
7. Investigar serviços e parâmetros Fiat específicos com documentação e validação na ECU.

## Ambiente
- Android Studio (versão estável recente)
- JDK 17
- Android SDK 35
- Gradle 8.9

Abra a pasta do projeto no Android Studio e execute a configuração Gradle.

## Segurança e limitações
O aplicativo está em modo somente leitura. Não executa comandos de atuadores, limpeza de DTCs ou alterações de codificação. Os dados dependem da ECU, do protocolo e da qualidade do adaptador. A tela atual usa Bluetooth Classic SPP; BLE ainda não foi implementado. A leitura genérica de DTC não substitui diagnóstico profissional e não confirma, sozinha, a causa de uma falha.

Build automatizado validado via GitHub Actions.
