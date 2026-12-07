# @elthoria/oracle

Provider-neutral oracle contracts and deterministic single-player workflow orchestration for Elthoria-compatible hosts.

The package owns oracle snapshots, table/fate/chaos request contracts, the client port, and the RxJS workflow controller. Hosts provide transport, persistence, credentials, and provider adapters through `WorldOracleClientPort`; Angular presentation is published separately as `@elthoria/oracle-ui`.
