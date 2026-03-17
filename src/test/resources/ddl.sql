/*==============================================================*/
/* DBMS name:      MySQL 5.0                                    */
/* Created on:     16.03.2026 16:39:29                          */
/*==============================================================*/


/*==============================================================*/
/* Table: BALANCE                                               */
/*==============================================================*/
create table BALANCE
(
   ACCOUNT_ID           bigint not null auto_increment  comment '',
   BALANCE              numeric(11,2) not null default 0  comment '',
   VERSION              bigint not null default 0  comment '',
   primary key (ACCOUNT_ID)
);

/*==============================================================*/
/* Table: BALANCE_HIST                                          */
/*==============================================================*/
create table BALANCE_HIST
(
   HIST_ID              bigint not null auto_increment  comment '',
   TRANS_ID             bigint not null  comment '',
   ACCOUNT_ID           bigint not null  comment '',
   BALANCE_BEFORE       numeric(11,2) not null  comment '',
   BALANCE_AFTER        numeric(11,2) not null  comment '',
   primary key (HIST_ID)
);

/*==============================================================*/
/* Table: TRANSACTION                                           */
/*==============================================================*/
create table TRANSACTION
(
   TRANS_ID             bigint not null auto_increment comment '',
   ACCOUNT1_ID          bigint not null  comment '',
   ACCOUNT2_ID          bigint not null  comment '',
   TRANS_DT             datetime not null  comment '',
   AMOUNT               numeric(11,2) not null  comment '',
   primary key (TRANS_ID)
);

alter table BALANCE_HIST add constraint FK_BALANCE__REFERENCE_TRANSACT foreign key (TRANS_ID)
      references TRANSACTION (TRANS_ID) on delete restrict on update restrict;

alter table BALANCE_HIST add constraint FK_BALANCE__REFERENCE_BALANCE foreign key (ACCOUNT_ID)
      references BALANCE (ACCOUNT_ID) on delete restrict on update restrict;

alter table TRANSACTION add constraint FK_TRANSACT_REFERENCE_BALANCE foreign key (ACCOUNT1_ID)
      references BALANCE (ACCOUNT_ID) on delete restrict on update restrict;

alter table TRANSACTION add constraint FK_TRANSACT_REFERENCE_BALANCE2 foreign key (ACCOUNT2_ID)
      references BALANCE (ACCOUNT_ID) on delete restrict on update restrict;

