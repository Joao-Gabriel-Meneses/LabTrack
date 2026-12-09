tarefa 3 - GERENCIAMENTO DO CICLO DE VIDA DAS AMOSTRAS

Implemente o mecanismo responsável pelo gerenciamento das mudanças de estado das amostras biologicas. As alterações deverão respeitar as politicas de transição e as condições estabelecidas pelo sistema, considerando que essas politicas podem sofrer modificações.

REQUISITOS FUNCIONAIS

1. As transições permitidas deverão ser determinadas pelas politicas vigentes no sistema. 
2. As condiç~pes associadas as transições deverão ser interpretadas integralmente considerando os fatos disponiveis, os operadores NOT, AND e OR e o agrupamento por parenteses.
3. A interpretação devera respeitar a precedencia dos operadores NOT, AND e OR, nessa ordem, considerando not como operador unário e AND e OR como operadores binarios com associatividade a esquerda.
4. As expressoes deverão respeitar os identificadores e os operadores reconhecidos pelo sistema, com distinção entre letras maiusculas e minusculas.
5. Espaços e tabulações sao separadores válidos. Parenteses não precisam estar separados dos demais elementos.
6. Expressoes vazias, incompletas ou que contenham caracteres, identificadores ou construções não reconhecidas devrão ser consideradas invalidas, independentemente de seu resultado logico.
7. A repetição de uma operação anteriormente concluida, com o mesmo identificador, tipo de operação e conteudo equivalente devera retornar o resultado originalmente registrado, com replayed = true, sem produzir os novos efeitos, independentemente do estado atual da amostra.
8. Operações concluidas pela primeira vez deverao retornar replayed = false.
9. A reutilização de um identificador de operção com conteudo ou finalidade diferente deverá ser considerada conflito. 
10. Operações malsucedifas nao deverão produzir efeitos persistentes nem consumir definitivamente seus identificadores.

As validações deverão respeitar o seguinte ordem de precedencia:

SITUAÇÃO - RESULTADO ESPERADO

1. Identificador de operação ausente ou em branco - OPERATION_ID_REQUIRED
2. Ator ausente ou em branco - ACTOR_REQUIRED
3. Estado de destino ausente - TRANSITION_NOT_ALLOWED
4. Amostra inexistente - NotFoundException
5. Operação anteriormente registrada - Aplicação das regras de idempotencia.
6. Transição nao permitida - TRANSITION_NOT_ALLOWED
7. Expressao invalida - INVALID_GUARD
8. Condição nao satisfeita - GUARD_FAILED

Operações com identificadores conflitantes deverão retornar OPERATION_ID_CONFLICT. A alteração do estado da amostra, o registro do evento correspondente e o registro da operação deverão constituir uma unica operação atomica.
O resultado de chamadas concocrrentes sobre uma mesma amostra ou com um mesmo identificador de operação deverá ser equivalente ao de alguma execução seqencial válida. Não poderao ocorrer eventos de transição concorrentes originados de um mesmo estado nem efeitos duplicados para um mesmo identificador de operação. Conflitos de infraestrutra relacionados a concorrencia nao deverão ser propagados diretamente ao solicitante. O tratamento desses confltos deverá respeitar o limite total de tentativas onfigurado na aplicação, incluindo a tentativa inicial. Quando esse limite for esgotado sem sucesso, devera ser retornado CONCURRENCY_EXHAUSTED. Falhas simuladas pela infraestrutura de instrumentação deverao ser propagadas sem novas tentativas e sem produzir efeitos persistentes.
