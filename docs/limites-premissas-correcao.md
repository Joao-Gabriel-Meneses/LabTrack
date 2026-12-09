- sem dependencias externas alem das declaradas em pom.xml.
- a correcao nao usa entradas fora desses limites e você nao precisa trata-las:
textos: operationId e requestId com até 80 caracteres, ator, acao e enventID com até 60, expressoes de guard até 300.
até 20 itens e 50 lotes condidatos por reserva e até 150 amostras por alocação.
até 100.000 eventos por auditoria.
canonVersion é sempre 1 ou 2.
a coreeção não executa, sobre a mesma amostra, alocação(tarefa 2) ao mesmo tempo que transições (tarefa 3).
no maximo 32 chamadas simultaneas.
- limites de desempenho (máqunina comum, JVM aquecida pelo proprio teste): auditar cadeias que somam cerca de 20.000 eventos, com ramos, em até 4s; auditar uma cadeia de 100.000 eventos em até 5 s; alocar 150 amostras em até 10 s; relatorio com 500 amostras em ate 5 s e no máximo 15 comandos sql.
- modelo de ameaça da cadeia de custodia: quem consegue alterar a tabela de eventos (inclusive reclaculado todos os hashes) nao consegue alterar o custodychackpoint, que representa uma ancora publicada fora do sistema. o checkpoint é a unica proteção contrareescritacompleta do historico.
- a correcao roda cada tarefa de duas formas: isolada (as tarefas 3 e 5 usam uma tarefa 1de referencia) e integrada (só o seu código). Um erro numa tarefa não derruba a nota isolada das outras.