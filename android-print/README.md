# MENUX Print Android 0.1.0 • piloto
Android 8 ou mais recente. Impressora pareada via Bluetooth clássico SPP, comandos ESC/POS GS v 0, 384 pontos (58 mm) ou 576 (80 mm). Exige teste físico. Use o teste do Windows 2.6 como referência. A fonte incorporada é um subconjunto renomeado de Liberation Sans, com métricas compatíveis com Arial. Licença em assets/OFL.txt.

## Uso
Pareie no Android. Entre no aplicativo, permita dispositivos próximos e notificações e escolha a loja, o dispositivo e a largura. Confira a comanda de teste em papel antes de ativar. Use apenas um impressor automático por loja. Desative o Windows antes de ativar o Android.

O serviço consulta a mesma função menux_order_delta do painel a cada 15 segundos enquanto ativo. Mantenha hora automática e internet. O relógio do celular define o início e o dia usa o horário de Brasília. A consulta considera os últimos 100 pedidos do dia. Pedidos anteriores à ativação, cancelados ou já concluídos são ignorados. Após interrupção, virada do dia ou perda de internet confira pedidos no painel. Não há confirmação física de impressão. O registro local por pedido dura sete dias e começa antes de transmitir. Queda durante o envio exige conferência e eventual reimpressão manual.

Sessão em memória com as permissões do lojista. Não há credenciais privadas no APK. A assinatura é exclusiva do piloto. Atualização com outra chave requer desinstalar a versão de teste, o que limpa o registro local.

## Compilação e testes
Execute bash build.sh com JDK 17 ou 21, Android SDK 35 e Build Tools 35. Defina ANDROID_JAR como o caminho do android.jar, TOOLS como a pasta de build-tools, KEYSTORE como o arquivo de assinatura local e PASS como a senha. Nunca publique a chave ou a senha.

Para comparar os blocos da comanda, use org.json 20240303 e o script original da versão 2.6. Execute na pasta do projeto Android.

    javac -cp "$JSON_JAR" -d out/test Ticket.java Jobs.java tests/Check.java
    java -ea -cp "out/test:$JSON_JAR" br.com.menuxdelivery.printbeta.Check | TZ=America/Sao_Paulo python3 tests/compare.py "$WINDOWS_SOURCE"
