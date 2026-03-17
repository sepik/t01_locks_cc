import "@typespec/http";
import "@typespec/rest";
import "@typespec/openapi3";

using TypeSpec.Http;
using TypeSpec.Rest;

@service(#{title: "Transaction Service"})
@server("https://api.example.com", "Production server")
namespace TransactionService;

// ---------------------------------------------------------------------------
// Scalar types
// ---------------------------------------------------------------------------

/** Account identifier (BALANCE.ACCOUNT_ID, bigint) */
scalar AccountId extends int64;

/** Transaction identifier (TRANSACTION.TRANS_ID, bigint) */
scalar TransactionId extends int64;

/** Transfer amount — positive value with up to 2 decimal places (numeric 11,2) */
@minValue(0.01)
scalar Amount extends decimal128;

/** Delay before transaction execution in milliseconds */
@minValue(0)
scalar DelayInMillis extends int64;

/** Number of retry attempts on failure (0 = no retries) */
@minValue(0)
scalar RetryCount extends int32;

// ---------------------------------------------------------------------------
// Request model
// ---------------------------------------------------------------------------

/** Request body for creating a transaction */
model CreateTransactionRequest {
  /**
   * Identifier of the source account (sender).
   * Must exist in the BALANCE table.
   * Must differ from accountId2.
   */
  accountId1: AccountId;

  /**
   * Identifier of the destination account (receiver).
   * Must exist in the BALANCE table.
   * Must differ from accountId1.
   */
  accountId2: AccountId;

  /**
   * Transfer amount.
   * Debited from accountId1 and credited to accountId2.
   * Must be strictly greater than zero.
   */
  amount: Amount;

  /**
   * Delay before the transaction is applied (in milliseconds).
   * 0 means immediate execution.
   */
  delayInMillis: DelayInMillis;

  /**
   * Maximum number of retry attempts on transient failure
   * (e.g. deadlock, DB timeout).
   * 0 disables retries — the error is returned immediately.
   */
  retryCount: RetryCount;

  /**
   * Lock type PESSIMISTIC or OPTIMISTIC
   */
  lock: LockType;
}

// ---------------------------------------------------------------------------
// Response models
// ---------------------------------------------------------------------------

/** Successful response — returns the identifier of the created transaction */
model CreateTransactionResponse {
  /**
   * Identifier of the created transaction (TRANSACTION.TRANS_ID).
   * Can be used to retrieve status or balance history later.
   */
  tranId: TransactionId;

  attempts: RetryCount;
}

/** Request body for cleaning and initializing the system */
model CleanRequest {
  /** * Number of accounts to initialize in the BALANCE table after cleaning.
   */
  accounts: int32;
}

/** Summary of all transactions and total balance */
model TransactionSummary {
  /** Total balance across all monitored accounts */
  totalBalance: decimal128;

  /** Total number of transactions processed */
  transactionCount: int64;
}

/** Standard error response */
@error
model ErrorResponse {
  /** Machine-readable error code */
  code: string;

  /** Human-readable error description */
  message: string;
}

enum LockType {
  PESSIMISTIC,
  OPTIMISTIC,
}

// ---------------------------------------------------------------------------
// Routes
// ---------------------------------------------------------------------------

@route("/transaction")
interface Transactions {
  /**
   * Create a new fund transfer transaction between two accounts.
   *
   * Behavior:
   * - Debits `amount` from `accountId1` and credits it to `accountId2`.
   * - If `retryCount > 0`, the server retries on transient failures before giving up.
   * - `accountId1` and `accountId2` must reference existing BALANCE records.
   * - `accountId1` must not equal `accountId2`.
   */
  @post
  @summary("Create a transaction")
  create(
    @header contentType: "application/json",
    @body body: CreateTransactionRequest,
  ):
    | {
        /** Transaction successfully created  */
        @statusCode statusCode: 201;
        @body response: CreateTransactionResponse;
      }
    | {
        /** Request validation failed (e.g. missing field, amount ≤ 0) */
        @statusCode statusCode: 400;
        @body error: ErrorResponse;
      }
    | {
        /** Business rule violated (e.g. account not found, accountId1 == accountId2) */
        @statusCode statusCode: 422;
        @body error: ErrorResponse;
      }
    | {
        /** Internal server error */
        @statusCode statusCode: 500;
        @body error: ErrorResponse;
      };

/**
   * Delete all transactions and re-initialize the balance table.
   * * Behavior:
   * - Wipes all records from TRANSACTION and BALANCE_HIST tables. [cite: 21]
   * - Resets the BALANCE table and creates the specified number of accounts.
   */
  @route("/clean")
  @post
  @summary("Clean transactions and init accounts")
  clean(
    @header contentType: "application/json",
    @body body: CleanRequest
  ): {
    /** System successfully cleaned and initialized */
    @statusCode statusCode: 204;
  } | {
    /** Error during cleanup process */
    @statusCode statusCode: 500;
    @body error: ErrorResponse;
  };

  /**
   * Get the summary of all transactions and current total balance.
   */
  @route("/summary")
  @get
  @summary("Get transactions summary")
  summary(): {
    @statusCode statusCode: 200;
    @body body: TransactionSummary;
  } | {
    @statusCode statusCode: 500;
    @body error: ErrorResponse;
  };
}