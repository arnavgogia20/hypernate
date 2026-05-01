/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

import hu.bme.mit.ftsrg.hypernate.HypernateException;
import lombok.experimental.StandardException;

/** Exception thrown when a rich query execution fails. */
@StandardException
public class QueryExecutionException extends HypernateException {}
