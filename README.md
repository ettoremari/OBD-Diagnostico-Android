# OBD Diagnóstico Professional

Aplicativo Android nativo para diagnóstico automotivo via adaptadores ELM327.

## Objetivo inicial
- Comunicação Bluetooth Classic (SPP) com ELM327.
- Camada de protocolo AT/OBD-II isolada da interface.
- Leitura de PIDs genéricos, DTCs e identificação do veículo quando disponíveis.
- Histórico local e suporte futuro a protocolos e serviços específicos Fiat.

## Ambiente
- Android Studio (versão estável recente)
- JDK 17
- Android SDK 35

## Segurança e limitações
O aplicativo começa em modo somente leitura. Não executa comandos de atuadores, limpeza de DTCs ou alterações de codificação. Os dados dependem da ECU e do adaptador; parâmetros proprietários Fiat só serão habilitados após documentação e validação.
