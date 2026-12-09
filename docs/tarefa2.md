tarefa 2 - ALOCAÇÃO DE AMOSTRAS

implemente o mecanismo responsavel pela distribuição das amostras biologicas em uma corrida de sequenciamento. A solução devera considerar as caracteristicas das amostras, a disponiblidade dos recursos, as prioridades, as restrições laboratoriais e as configurações existentes no sistema.

REQUISITOS FUNCIONAIS

1. Somente amostras com estado RECEBIDA poderão ser alocadas
2. Os controles positivo e negativo deverão ocupar as posições estabelecidas nas configurações da aplicação
3. Cada controle deverá receber um barcode nao bloqueado, independentemente da quimica
4. Cada amostra deverá receber um barcode nao bloqueado, compativel com seu protocolo e permitido por suas restrições individuais. 
5. Todos os barcodes utilizados na corrida, incluindo aqueles atribuidos aos controles, deverão ser distintos.
6. A capacidade da placa e os limites de amostras por laboratorio deverão ser respeitados.
7. A distribição deverá maximizar a quantidade de amostras urgentes alocadas. Entre as distrbuições que satisfaçam esse objetivo, deverá ser selecionada ma que maximize a quantidade total de amostras alocadas. 
8. As amostras selecionadas deverão ocupar consecutivamente os possos livres em ordem crescente de posição, respeitando a ordenação por prioridade, data de coleta e código.
9. Cada poço ocupado deverá possuir um registro correspondente de ocupação, incluindo os poços destinados aos controles. 
10. As amostras alocadas deverao ter seus estados alterarados para ALOCADA e seus respectivos históricos atualizados, utilizando ALLOCATOR como ator da operação.
11. As amostras não alocadas deverão ser identificadas no resultado, respeitando a mesma ordenação de prioridade, sem alteração de seus estados.
12. Os registros de ocupação deverão ser apresentados em ordem crescrente de posição na placa.

As seguintes situações deverão ser tratadas, respeitando a ordem de precedencia apresentada:

SITUAÇÃO - RESULTADO ESPERADO

1. Corrida inexistente - NotFoundException
2. Corrida previamente ocupada - RUN_ALREADY_ALLOCATED
3. Ausencia de amostras na requisição - EMPTY_ALLOCATION
4. Identificadores de amostras repetidos - DUPLICATE_SAMPLE
5. Amostra inexistente - NotFoundException
6. Amostra com estado diferente de RECEBIDA - SAMPLE_NOT_RECEIVED
7. Impossibilidade de atribuir barcodes aos controles - BARCODES_EXHAUSTED

Qualquer distribuição que satisfaça integralmente as restrições e alcance os objetivos de otimização será considerada válida. A operação deverá ser atomica. Em caso de falha durante sua execução,
inclusive falhas de infraestrutura, nenhuma alteração parcial poderá permanecer registrada. A implementação deverá respeitar os limites de desempenho estabelecidos nesta avaliação. 

