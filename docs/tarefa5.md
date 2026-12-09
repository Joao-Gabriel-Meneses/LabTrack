Relatorio de desempenho laboratorial
- implemente o mecanismo de geração de relatorios de desempenho dos laboratorios. O relatorio devera apresentar indicadores relacionafos ao tempo efetivo de processamento das amostras, considerando a confiabilidade dos registros, as particularidades operacionais de cada laboratorio, seus calendarios e os periodos de interrupção das atividades.

Requisitos funcionais:
- somente amostras com hitoricos aprovados pela auditoria de cadeia de custodia deverao integrar o relatorio.
- a auditoria devera considerar o checkpoint da amostra, quando existente, e as politicasde transição vigentes o sistema.
- o periodo de processamento devera ser determinado pelo primeiro evento status:recebida e pelo primeiro evento  STATUS:LAUDADA, considareandoa sequencia dos eventos.
- amostras que nao possuam ambos os eventos deverao ser desconsideradas.
- a inclusao da amostra no relatorio devera considerar a data local de conclusao do laudo, no fuso horario do respectivo laboratiorio.
- as datas inicial e final do periodo solicitado deverao ser inclusivas.
- o tempo util de processamento deverá considerar exclusivamente os periodos de expediente compreendidos entre o recebimento e a conclusao do laudo.
- o expediente devera considerar os dias de segunda a sexta-feira os horarios de funcionamento e pausas estabrlrcidas nos calendarios dos laboratorios.
- deverao ser considerados os feriados globais, os feriados especificos do laboratorio e os periodos de suspensao associados a amostra.
- os periodos de suspenssao somente deverao reduzir o tempo util quanfo coincidirem com periodos  de expediente compreendidos no intervalo de processamento.
- periodos de suspensao sobrepostos na poderao ser descontados mais de uma vez.
- o calculo do tempo util devera preservar a precisao temporal até sua conclusao, sendo o resultado total de cada amostra truncado para minutos inteiros.

Para cada laboratorio, deverao ser apresentados os seguintes indicadores:
quantidade:total de amostras elegiveis no periodo;
mediana:percentil 50 do tempo util de processamento;
p90: percentil 90 do tempo util de rpocessamento;
cumprimento SLA:quantidade de amostras cujo tempo util nao ultrapassou o limite configurado.

Os percentis deverão ser calculados pelo metodo do posto mais proximo(nearest rank) sem interpolação. considerando n observações ordenadas de forma crescentes, o percentil P corresponde ao valor localizado na posição ceil (P x n /100), com a contagem das posições iniciada em 1. Laboratorios sem amostras elegiveis nao deverao ser apresentados. os resultrados deverao respeitasr a ordenação crescente por codigo do laboratorio.

- as seguintes situações deverão ser tratadas:
data inicial nula:INVALID_RANGE
data final nula:INVALID_RANGE
data inicial posterior a data final:INVALID_RANGE

a implementação deverá respeitar os limites de desempenho e quantidade de comandos SQL estabelecidos nesta avaliação. A quantidade de comandos SQL executados nao deveá crescer em função do número de amostras processadas.