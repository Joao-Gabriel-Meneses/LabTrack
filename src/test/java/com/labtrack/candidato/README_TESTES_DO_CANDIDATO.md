# Seus testes

Escreva aqui (pacote `com.labtrack.candidato`) os seus próprios testes das 5 tarefas.

Eles valem 10 pontos e são avaliados por **mutação**: na correção, os seus testes são executados
primeiro contra uma implementação de referência correta (devem passar todos) e depois contra versões
com defeitos plantados. Cada versão defeituosa que algum teste seu reprovar conta como detectada.

Regras:
- Use `@SpringBootTest` e `@ActiveProfiles("test")`, como nos testes de exemplo. Pode usar `TestData`.
- Teste apenas o contrato do ENUNCIADO. Um teste que dependa de um detalhe que o contrato deixa livre
  (por exemplo, qual barcode exato uma amostra recebe quando há várias soluções ótimas) vai falhar na
  referência e zera este item.
- Nomeie as classes com sufixo `Test`.
