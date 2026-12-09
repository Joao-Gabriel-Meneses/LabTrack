tarefa 1 - AUDITORIA DA CADEIA DE CUSTODIA

Implemente um mecanismo de auditoria capaz de verificar a integridade e a consistencia do historico de uma amostra biologica, considerando a possibilidade de adulterações , duplicações, inconsistencias
registros concorrentes e divergencias entre o historico e o estado atual da amostra. A solução deverá identificar o historico valido independentemente da ordem em que os eventos forem recebidos, respeitando
os mecanismos de integridade e as politicas de transição existentes no sistema.

REQUISITOS FUNCIONAIS
1. A auditoria devera considerar as diferentes versoes de representação dos eventos utilizados pelo sistema.
2. Registros como mesmo identificador e hash deverão ser considerados cópias de um mesmo evento, prevalecendo a primeira ocorrencia.
3. Um historico válido deverá respeitar o encadeamento criptografico a partir do hash genese da amostra, a integridade individual dos hashes, a numeração sequencial iniciada em 1, a ordem cronologica nas decrescente com precisao integral e a unicidade dos identificadores dos eventos.
4. Os eventos que representem alterações de estado deverão indicar estados reconhecidos pelo sistema e respeitar as transições permitidas pela politica recebida, considerando CADASTRADA como estado inicial, sem reavaliação das expressoes de guarda.
5. Um historico vazio será considerado valido na ausencia de checkpoint. 
6. Quando existir uma referencia externa de integridade (checkpoint), o historico selecionado deverá conter o evento correspondente à posição e ao hash registrados nessa referencia.
7. Entre os historicos válidos que satisfaçam as condições anteriores, deverá ser selecionado aquele com maior numero de eventos. Em caso de empate, deverá prevalecer a menor sequencia lexicografica dos pares (identificador, hash).
8. O estado reconstruido a partir do historico deverá ser confrontado com estado persistido da amostra
9. As listas de resultados deverão conter os identificadores dos eventos.

As inconsistencias deverão ser reportadas conforme a seguinte ordem de precedencia:

INCONSISTENCIA - CODIGO
1. Impossibilidade de alcançar o checkpoint - CHECKPOINT_UNREACHABLE
2. Existencia de eventos orfãos - ORPHAN_EVENTS
3. Divergencia entre o estado reconstruido e o estado persistido - STATE_MISMATCH

A posição da inconsistencia deverá corresponder à sequencia do checkpoint, à menor sequencia entre os eventos órfãos ou ao comprimento do historico selecionado.
Quando o checkpoint nao puder ser alcançado, o historico selecionado deverá ser vazio e todos os eventos, exceto as copias deverão ser reportados como orfaos. 
Na ausencia das inconsistencias especificadas, a auditoria deverá retornar um resultado válido. 
A auditoria deverá operar exclusivamente sobre os dados recebidos, sem modifica-los ou realizar consultas adicionais ao banco de dados, respeitando os limites de desempenho estabelecidos nesta avaliação.
Precondiçãpo: eventos bem formados distintos possuem hashes distintos.